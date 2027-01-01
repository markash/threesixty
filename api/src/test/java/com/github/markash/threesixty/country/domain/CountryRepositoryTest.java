package com.github.markash.threesixty.country.domain;

import com.github.markash.threesixty.persistence.EmbeddedDynamoDb;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CountryRepositoryTest {

    private static EmbeddedDynamoDb dynamoDb;
    private CountryRepository repository;

    @BeforeAll
    static void startDynamoDb() {
        dynamoDb = new EmbeddedDynamoDb();
    }

    @AfterAll
    static void stopDynamoDb() {
        dynamoDb.close();
    }

    @BeforeEach
    void createTable() {
        repository = new CountryRepository(dynamoDb.enhancedClient(), EmbeddedDynamoDb.properties());
        repository.createTable();
    }

    @AfterEach
    void dropTable() {
        repository.deleteTable();
    }

    private static Country southAfrica() {
        return new Country(160, "South Africa", "Republic of South Africa", "Independent State", null, null,
                "Pretoria (administrative), Cape Town (legislative), and Bloemfontein (judical)",
                "ZAR", "Rand", "+27", "ZA", "ZAF", "710", ".za");
    }

    @Test
    void findByIdReturnsAllAttributes() {
        repository.save(southAfrica());

        Country country = repository.findById("ZA").orElseThrow();

        assertThat(country).usingRecursiveComparison().isEqualTo(southAfrica());
    }

    @Test
    void serviceReturnsCountriesOrderedByCommonName() {
        repository.save(southAfrica());
        repository.save(new Country(36, "Australia", "Commonwealth of Australia", "Independent State", null, null,
                "Canberra", "AUD", "Dollar", "+61", "AU", "AUS", "036", ".au"));

        assertThat(new CountryService(repository).findCountries())
                .extracting(Country::getCommonName)
                .containsExactly("Australia", "South Africa");
    }
}
