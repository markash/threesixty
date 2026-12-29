INSERT INTO TIMELINE
(
      ID
    , NAME
    , START_DATE
    , END_DATE
    , ACTIVE
    , CREATED_DATE
    , CREATED_BY
) VALUES (
      NEXT VALUE FOR timeline_seq
    , 'Test Timeline'
    , '2024-05-01'
    , '2024-05-31'
    , 1
    , '2024-05-31'
    , 'MarkA'
);

INSERT INTO ACTIVITY
(
      ID
    , ACTIVITY_TYPE
    , ACTIVE
    , TIMELINE_ID
) VALUES (
      NEXT VALUE FOR activity_seq
    , 'MILESTONE'
    , 1
    , (SELECT ID FROM TIMELINE WHERE NAME = 'Test Timeline')
);

INSERT INTO MILESTONE
(
      ID
    , DUE_DATE
) VALUES (
      (SELECT MAX(ID) FROM ACTIVITY)
    , '2024-05-17'
);


INSERT INTO TIMELINE
(
      ID
    , NAME
    , START_DATE
    , END_DATE
    , ACTIVE
    , CREATED_DATE
    , CREATED_BY
) VALUES (
   NEXT VALUE FOR timeline_seq
 , 'Other Timeline'
 , '2024-06-01'
 , '2024-06-30'
 , 1
 , '2024-05-31'
 , 'MarkA'
 );

INSERT INTO ACTIVITY
(
  ID
, ACTIVITY_TYPE
, ACTIVE
, TIMELINE_ID
) VALUES (
           NEXT VALUE FOR activity_seq
         , 'MILESTONE'
         , 1
         , (SELECT ID FROM TIMELINE WHERE NAME = 'Other Timeline')
         );

INSERT INTO MILESTONE
(
  ID
, DUE_DATE
) VALUES (
           (SELECT MAX(ID) FROM ACTIVITY)
         , '2024-06-21'
         );
