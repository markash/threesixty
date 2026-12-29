# ThreeSixty Migration Work Plan
**Date:** 2026-12-28  
**Scope:** Rewrite from Spring Boot 3.3 + Vaadin Flow 24 to Spring Boot 3.x + Angular 18+ with DynamoDB persistence and BFF authentication

---

## 1. Current State

ThreeSixty is a 360-degree performance review application deployed to Azure App Service. It is a Maven multi-module project with three modules.

| Module | Role | Port |
|---|---|---|
| `Country` | ISO reference data library — Country entity, repository, service | library |
| `Assessment` | Backend service — Timeline, Activity, Milestone domain; REST API via Spring Data REST | 8002 |
| `Web` | Frontend host — Vaadin Flow 24 + Hilla (React TSX shell), Spring Security OAuth2/OIDC (Azure AD) | 8080 |

**Runtime stack:** Java 21, Spring Boot 3.3.2, Vaadin 24.4, H2 in-memory database (no production database configured), Azure AD OIDC, deployed to Azure App Service via GitHub Actions.

**Key gaps in the current code:**
- `TimelineService.persist()` returns null — the body was never written
- `StuffView` has the `CountryService` and grid data wired but commented out
- Assessment domain exists only in a UI placeholder; no backend `Assessment`, `AssessmentRating`, or `Discipline` entities are present in the current modules (they are in `src/main/upgrade-archive`)
- H2 in-memory database loses all data on restart
- No production database is configured
- Tests mix JUnit 3 (`AppTest extends TestCase`) with JUnit 5
- Large blocks of commented-out MongoDB query code throughout the codebase

---

## 2. Target Architecture

```
Browser
  │  SESSION cookie (HttpOnly, SameSite=Lax)
  ▼
Spring Boot API  :8080  (BFF + resource server combined)
  ├── /                  → serves Angular static files (bundled into JAR)
  ├── /login/oauth2/**   → OIDC authorization code flow with Azure AD
  ├── /logout            → OIDC back-channel logout
  ├── /api/**            → REST controllers (JSON)
  └── /**               → forwards to index.html (Angular client-side routing)

Persistence: AWS DynamoDB
Auth: Azure AD OIDC (server-side confidential client — BFF pattern)
CI/CD: GitHub Actions → Azure App Service (unchanged topology)
```

**Module consolidation:** The three current Maven modules (`Country`, `Assessment`, `Web`) are merged into a single `api` module. There is no meaningful domain boundary between Country and Assessment at this scale, and the Web module's only remaining role is security configuration and REST controllers.

---

## 3. Authentication — BFF Pattern

The browser never holds a token. The Spring Boot application acts as the confidential OAuth2 client, owns the OIDC flow with Azure AD, stores tokens server-side in the HTTP session, and attaches `Authorization: Bearer` headers to any downstream calls.

### Spring Security configuration

```java
@Bean
SecurityFilterChain filterChain(HttpSecurity http,
        ClientRegistrationRepository repo) throws Exception {

    // Cookie-based CSRF readable by Angular's HttpClientXsrfModule
    http.csrf(csrf -> csrf
        .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
        .csrfTokenRequestHandler(new CookieCsrfTokenRequestHandler()));

    http.authorizeHttpRequests(auth -> auth
        .requestMatchers("/", "/index.html", "/assets/**", "/*.js", "/*.css").permitAll()
        .requestMatchers("/actuator/health").permitAll()
        .anyRequest().authenticated());

    // Return 401 to Angular XHR — not a redirect to the login page
    http.exceptionHandling(e -> e
        .authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)));

    http.oauth2Login(Customizer.withDefaults());

    var logoutHandler = new OidcClientInitiatedLogoutSuccessHandler(repo);
    logoutHandler.setPostLogoutRedirectUri("{baseUrl}/");
    http.logout(logout -> logout.logoutSuccessHandler(logoutHandler));

    return http.build();
}
```

### Angular side

- `HttpClientXsrfModule` reads the `XSRF-TOKEN` cookie (written by `CookieCsrfTokenRepository`) and sends `X-XSRF-TOKEN` on every mutating request — no custom interceptor needed for CSRF.
- A single `HttpInterceptor` catches `401` responses and redirects to `/oauth2/authorization/azure` to re-initiate the OIDC flow.
- No MSAL library required in Angular.

### Session expiry

The current `VaadinSessionConfiguration` class is deleted. Session lifecycle is managed by Spring Session (or the embedded Tomcat session manager). The Angular 401 interceptor handles expired sessions transparently.

### Path from BFF to microservices (future)

If the API is later split into separate microservices, the BFF can be extracted into a Spring Cloud Gateway module. The API modules switch from `oauth2Login` to `oauth2ResourceServer` (bearer token validation against the Azure AD JWKS endpoint). That migration is mechanical; no business logic changes.

---

## 4. Data Model — DynamoDB

### Design principles applied

- Access patterns drive the schema, not normalisation.
- Assessment and its ratings are stored as a **single DynamoDB document** (one item, ratings embedded as a List attribute).
- Reference data (Discipline, Objective, etc.) is denormalised into the assessment document at write time.
- All IDs are UUIDs (DynamoDB requires string or binary partition keys; JPA auto-increment longs are incompatible).
- Auditing (`createdBy`, `createdDate`, `modifiedBy`, `modifiedDate`) is set explicitly in the service layer before every write.
- Optimistic locking via a `version` attribute and `ConditionExpression` guards concurrent edits.

### Assessment document (single item)

```
PK           ASSESSMENT#<uuid>
SK           METADATA
─────────────────────────────────────────────
id           String (UUID)
employeeId   String
managerId    String
periodId     String
status       String  (Creating | Created | EmployeeCompleted | ManagerCompleted | Reviewed)
score        Number  (stored computed value — recalculated before every save)
active       Boolean
version      Number  (optimistic lock counter)
createdBy    String
createdDate  String  (ISO-8601)
modifiedBy   String
modifiedDate String  (ISO-8601)
ratings      List<Map>
  └─ id              String (UUID)
     disciplineId    String
     disciplineName  String  (denormalised — avoids a join on every read)
     measurement     String
     weight          Number
     employeeRating  Number
     managerRating   Number
     reviewRating    Number
     rating          Number  (the agreed final value)
     score           Number  (stored computed value: weight * rating / weightingTotal)
     employeeComment String
     managerComment  String
```

**Item size:** ~500 bytes header + ~500 bytes per rating. A 20-rating assessment is ~11 KB, well under the 400 KB item limit.

**Write pattern:** Load → modify in memory → `assessment.calculate()` → `PutItem` with `ConditionExpression version = :expected`. One atomic write, no transactions needed.

**Read pattern:** `GetItem` returns the full document including all ratings in a single call. A parallel `BatchGetItem` fetches the employee, manager, and period objects by id for the UI.

### GSIs

| GSI | PK | SK | Covers |
|---|---|---|---|
| GSI1 | `employeeId` | `periodId` | Assessments for an employee; available periods for employee |
| GSI2 | `managerId` | `periodId` | Assessments a manager must action |
| GSI3 (keys-only projection) | `periodId` | `status` | Dashboard counts by period and status |

### Other tables

| Table | PK | SK | Notes |
|---|---|---|---|
| `User` | `USER#<id>` | `PROFILE` | Full user record |
| `User` | `USER#<id>` | `NOTIFICATION#<id>` | Notifications per user |
| `User` | `USER#<id>` | `KUDOS_RECEIVED#<id>` | Kudos received |
| `User` | `USER#<id>` | `KUDOS_SENT#<id>` | Kudos sent (wallet derived by query + sum) |
| `Period` | `PERIOD#<id>` | `METADATA` | Assessment period with deadlines |
| `ReferenceData` | `DISCIPLINE#<id>` | `METADATA` | Disciplines |
| `ReferenceData` | `OBJECTIVE#<id>` | `METADATA` | Objectives |
| `ReferenceData` | `RATINGQUESTION#<id>` | `METADATA` | Rating question templates |
| `ReferenceData` | `QUESTIONNAIRE#<id>` | `METADATA` | Questionnaire header |
| `ReferenceData` | `QUESTIONNAIRE#<id>` | `QUESTION#<id>` | Questions within a questionnaire |
| `Country` | `COUNTRY#<iso2>` | `METADATA` | ISO reference data (load-once, hold in memory) |
| `Identity` | `IDENTITY#<id>` | `METADATA` | Org tree node with `parentId` and materialised `ancestorPath` |

**Identity (org tree) note:** Store a `ancestorPath` string (e.g. `GLOBAL/TENANT/ORG/REGION`) on each node. This enables finding all descendants of a node with a single `begins_with` query instead of recursive round trips.

### Mandatory model changes before migration

1. **Convert Long IDs to UUIDs** — `Timeline`, `Activity`, and `Milestone` currently use JPA auto-increment `Long`. These must become `String` UUID fields.
2. **Explicit auditing** — Remove all `@EntityListeners(AuditingEntityListener.class)` and `AbstractAuditable` extension. Set `createdBy`, `createdDate`, `modifiedBy`, `modifiedDate` explicitly in service layer methods before each write.
3. **Score storage** — `assessment.calculate()` already exists. Call it before every save; persist the returned score value. Remove `@Transient` from `weightingTotal` logic (move it to a local variable in `calculate()`).
4. **Discipline denormalisation** — When adding or updating an `AssessmentRating`, copy `discipline.getName()` into `rating.disciplineName` at write time.

---

## 5. Full Domain Model (target)

Restored from upgrade-archive and current code combined:

```
Reference Data
  Country          — 14 ISO fields, keyed by iso2 code
  Discipline       — performance area (name, description)
  Objective        — named objective (name, description)
  Role             — Admin | User
  JobProfile       — id only
  Position         — references JobProfile

Organisation
  Identity         — hierarchical org tree (Global → … → Individual)
                     stores parentId + ancestorPath for efficient traversal

Users
  User             — full profile: name, email, role, country, position,
                     reportsTo (self-ref), picture reference
  UserNotification — notification per user with read/unread state

Assessment Period
  Period           — start/end LocalDate, four named deadlines
                     (publishAssessment, completeAssessment,
                      selfAssessment, managerAssessment), active flag
                     overlap-prevention enforced in service layer

Core Assessment
  Assessment       — employee + manager + period + status lifecycle +
                     embedded List<AssessmentRating> + computed score
  AssessmentRating — discipline (id + denormalised name), measurement,
                     weight, employeeRating, managerRating, reviewRating,
                     agreed rating, computed score, comments

  AssessmentStatus lifecycle:
    Creating → Created → EmployeeCompleted → ManagerCompleted → Reviewed

Questionnaire (rating templates)
  Questionnaire    — named set of RatingQuestions tied to a Period
  RatingQuestion   — phrase, integer answer, upper/lower bound, increment

Kudos
  Ideal            — a named cultural value (e.g. "Collaboration")
  Badge            — kudos badge with face value, linked to Ideal
  Kudos            — donor → recipient transaction with Badge and message
  KudosWallet      — derived balance computed from Kudos query results
```

---

## 6. Work Packages and Effort Estimates

### Phase 1 — Backend foundation (no UI)

| # | Task | Detail | Days |
|---|---|---|---|
| 1.1 | Merge modules into single `api` module | Consolidate Country, Assessment, Web-backend into one Spring Boot app; delete Web module's Vaadin dependencies | 1 |
| 1.2 | Replace JPA with DynamoDB Enhanced Client | Add `software.amazon.awssdk:dynamodb-enhanced`; remove all JPA/Hibernate/H2 dependencies; configure `DynamoDbClient` bean | 1 |
| 1.3 | Convert auto-increment Long IDs to UUIDs | `Timeline` → `String` PK; `Activity`, `Milestone` → `String` PK; update test SQL fixtures | 0.5 |
| 1.4 | Restore domain model from upgrade-archive | Port `Assessment`, `AssessmentRating`, `Discipline`, `Objective`, `Period`, `User` (full), `Role`, `Position`, `JobProfile`, `Identity`, `Questionnaire`, `RatingQuestion`, `Kudos`, `Badge`, `Ideal` as `@DynamoDbBean` classes | 3 |
| 1.5 | Create DynamoDB table schemas and GSIs | Define Assessment table (3 GSIs), User table, Period table, ReferenceData table, Country table, Identity table with `ancestorPath`; create via CloudFormation or CDK | 1 |
| 1.6 | Implement DynamoDB repositories | Replace Spring Data JPA repositories with DynamoDB Enhanced Client repository classes; implement all query methods from the archived repository interfaces | 3 |
| 1.7 | Service layer: explicit auditing + score calculation | Remove `AbstractAuditable`; add `auditChangedBy()` calls in all service save/delete methods; call `calculate()` before every Assessment save | 1 |
| 1.8 | Discipline denormalisation on write | In `AssessmentService.addRating()` and `updateRating()`, copy `discipline.getName()` into `rating.disciplineName` | 0.5 |
| 1.9 | Period overlap detection | Port `PeriodService.retrieveOverlappingPeriodDates()` logic; replace JPA query with DynamoDB scan + in-memory range check | 0.5 |
| 1.10 | Optimistic locking | Add `version` attribute to `Assessment`; apply `ConditionExpression` on PutItem; catch `ConditionalCheckFailedException` in service layer with retry | 1 |
| **Phase 1 total** | | | **~12.5 days** |

### Phase 2 — BFF security

| # | Task | Detail | Days |
|---|---|---|---|
| 2.1 | Replace Vaadin security config | Delete `VaadinWebSecurity`, `VaadinSessionConfiguration`; write new `SecurityConfig` with `CookieCsrfTokenRepository`, `HttpStatusEntryPoint(401)`, `oauth2Login`, `OidcClientInitiatedLogoutSuccessHandler` | 0.5 |
| 2.2 | `SpaController` for Angular routing | Map `/**` → `forward:/index.html` for all non-API, non-asset paths | 0.5 |
| 2.3 | `GET /api/me` controller | Map `OidcUser` claims (`preferred_username`, `given_name`, `family_name`, `zoneinfo`) to a `UserInfo` JSON response; replace `@BrowserCallable CurrentUserProvider` | 0.5 |
| 2.4 | Role mapping | Port `AzureGrantedAuthoritiesMapper`; map Azure AD `roles` claim to `SimpleGrantedAuthority` instances; annotate REST controllers with `@PreAuthorize` | 0.5 |
| 2.5 | Back-channel logout endpoint | Carry forward the `/back-channel-logout` path exclusion from `WebSecurity`; implement endpoint to invalidate the server-side session | 0.5 |
| **Phase 2 total** | | | **~2.5 days** |

### Phase 3 — REST API

| # | Task | Detail | Days |
|---|---|---|---|
| 3.1 | Assessment CRUD | `GET /api/assessments`, `GET /api/assessments/{id}`, `POST`, `PUT /api/assessments/{id}`, `DELETE` | 1 |
| 3.2 | Assessment ratings endpoints | `POST /api/assessments/{id}/ratings`, `PUT /api/assessments/{id}/ratings/{ratingId}`, `DELETE /api/assessments/{id}/ratings/{ratingId}` | 1 |
| 3.3 | Assessment status lifecycle | `POST /api/assessments/{id}/progress` — calls `assessment.progressStatus()` and saves | 0.5 |
| 3.4 | Period CRUD | `GET /api/periods`, `POST`, `PUT`, `DELETE`; overlap validation on create/update | 1 |
| 3.5 | Reference data endpoints | `GET /api/disciplines`, `GET /api/objectives`, `GET /api/questionnaires` | 0.5 |
| 3.6 | Country endpoint | `GET /api/countries` (served from in-memory cache) | 0.5 |
| 3.7 | User management | `GET /api/users`, `GET /api/users/{id}`, `PUT /api/users/{id}` (profile update) | 1 |
| 3.8 | Kudos endpoints | `GET /api/users/{id}/kudos`, `POST /api/users/{id}/kudos`, `GET /api/users/{id}/wallet` | 1 |
| 3.9 | Dashboard stats endpoint | `GET /api/periods/{id}/stats` — returns assessment counts by status | 0.5 |
| **Phase 3 total** | | | **~7 days** |

### Phase 4 — Angular frontend

| # | Task | Detail | Days |
|---|---|---|---|
| 4.1 | Angular scaffold | `ng new ui --standalone --routing`; configure `outputPath` → `../api/src/main/resources/static`; `HttpClientModule`, `HttpClientXsrfModule`; 401 interceptor | 1 |
| 4.2 | Shell layout and navigation | App layout component: drawer with `SideNav`, user avatar, page title; mirrors the current `@layout.tsx` | 1 |
| 4.3 | Login / session expired handling | 401 interceptor triggers `/oauth2/authorization/azure` redirect; session expired route showing message before redirect | 0.5 |
| 4.4 | Assessment list view | Table of assessments for the current user (employee + manager rows); status badge; link to edit | 1 |
| 4.5 | Assessment edit view — header | Period, employee, rater dropdowns; score / weighting / ratings summary row; Add and Publish buttons | 1 |
| 4.6 | Assessment edit view — ratings tab sheet | Tab per `AssessmentRating`; each tab: discipline, weight, rating selects; measurement textarea; self/other assessment textareas; score field (read-only computed) | 2 |
| 4.7 | Period management view | List of periods; create/edit form with date pickers; overlap validation error display | 1 |
| 4.8 | Reference data views | Discipline list/edit, Objective list/edit | 1 |
| 4.9 | Dashboard view | Assessment status counts by period (bar chart); kudos wallet widget | 1.5 |
| 4.10 | User profile view | Edit own profile; profile picture upload | 1 |
| 4.11 | Kudos view | Send kudos form; received kudos list | 1 |
| **Phase 4 total** | | | **~12 days** |

### Phase 5 — Build, test, CI/CD

| # | Task | Detail | Days |
|---|---|---|---|
| 5.1 | Maven `frontend-maven-plugin` | Run `ng build` during Maven package phase; output lands in `api/src/main/resources/static` | 0.5 |
| 5.2 | JUnit 5 test cleanup | Delete JUnit 3 `AppTest` classes; rewrite remaining tests with JUnit 5 and Mockito 5 | 0.5 |
| 5.3 | DynamoDB integration tests | Use DynamoDB Local (Docker) with Testcontainers for repository-layer tests; replace H2-dependent `@DataJpaTest` tests | 2 |
| 5.4 | Angular unit tests | Component tests for Assessment edit form (rating calculation, score display); auth interceptor test | 1.5 |
| 5.5 | Update GitHub Actions workflow | Single workflow: Maven build (includes `ng build`), Sonar scan, package, deploy to Azure App Service; remove separate `assessmentDeploy` job (modules merged) | 0.5 |
| **Phase 5 total** | | | **~5 days** |

---

## 7. Total Effort Summary

| Phase | Description | Days |
|---|---|---|
| 1 | Backend foundation | 12.5 |
| 2 | BFF security | 2.5 |
| 3 | REST API | 7 |
| 4 | Angular frontend | 12 |
| 5 | Build, test, CI/CD | 5 |
| **Total** | | **~39 days** |

These are single-developer estimates for focused work. Parallelising Phase 3 (REST API) with Phase 4 (Angular) once Phase 1 and 2 are stable reduces the calendar time by roughly one third.

---

## 8. Risk Register

| Risk | Impact | Mitigation |
|---|---|---|
| No production database today | High — data lost on every restart | Provision DynamoDB tables and configure AWS credentials before any other work starts |
| Assessment domain model is incomplete | High — Rating, Discipline, Objective, Questionnaire have no current-code backend | Port from `src/main/upgrade-archive/domain/rating` in Phase 1.4; treat the archive as the source of truth |
| Long IDs on Timeline/Activity/Milestone | Medium — incompatible with DynamoDB | Convert to UUID in Phase 1.3 before writing any DynamoDB repository code |
| Concurrent assessment edits (employee + manager editing simultaneously) | Medium — last write wins without locking | Implement optimistic locking (Phase 1.10) before the UI ships |
| Discipline denormalisation drift | Low — discipline name in a rating becomes stale if the discipline is renamed | Accept the trade-off; add a background job or admin tool to re-sync if names do change in practice |
| Azure AD OIDC back-channel logout | Low — session may not be fully invalidated without it | Phase 2.5 covers this; not a launch blocker |
| `TimelineService.persist()` was never finished | Low — the method body is empty | Rewrite in Phase 1.6 as part of the DynamoDB repository implementation |
| Commented-out MongoDB query code | Low — noise, not a functional risk | Delete all commented-out MongoDB code during Phase 1.4 domain port |

---

## 9. Decisions Made

| Decision | Choice | Rationale |
|---|---|---|
| BFF topology | Single JAR (Angular served from Spring Boot) | Simpler for current scale; extractable to Spring Cloud Gateway + separate API module later without domain changes |
| CSRF | `CookieCsrfTokenRepository.withHttpOnlyFalse()` | Native pairing with Angular's `HttpClientXsrfModule` — no custom interceptor needed |
| Token handling in Angular | None — Angular holds no tokens | BFF pattern keeps all tokens server-side |
| Assessment + Ratings storage | Single DynamoDB document | Eliminates transactions, eliminates joins, simplifies score consistency; item size remains well under 400 KB limit |
| Discipline name in rating | Denormalised at write time | Avoids a round trip on every assessment read; acceptable because discipline names rarely change |
| ID strategy | UUID strings throughout | Required for DynamoDB compatibility; also eliminates the sequence generator dependency |
| Auditing | Explicit in service layer | Spring Data JPA's `AbstractAuditable` has no DynamoDB equivalent; `auditChangedBy()` pattern already present in archived code |
| Score storage | Computed and stored on save | DynamoDB has no computed columns; `calculate()` already exists and is called before every save |
| Country data | In-memory cache | 250-row static dataset; load once at startup, no DynamoDB read on every user profile form |
| Org tree | Add `ancestorPath` materialised column | Avoids N serial DynamoDB round trips for recursive child lookups |

---

## 10. Out of Scope

The following items were identified during assessment but are not included in this work plan:

- **Notification delivery** (SendGrid email) — `SendGridMailingService` exists in the archive; wiring it back up is a separate feature
- **Profile picture upload** — referenced in `User`; storage backend (S3 or Azure Blob) not decided
- **User import from Excel** — `UserImportView` exists in the archive; not part of the core assessment workflow
- **Google Analytics tracking** — `${GOOGLE_TAG_CODE}` referenced in `application.yml`; add to Angular `index.html` when ready
- **Spring Cloud Gateway extraction** — the BFF-to-microservices migration path is documented in Section 3 but not planned here
- **Mobile client** — the BFF pattern supports a future token-based mobile client but that work is not scoped here
