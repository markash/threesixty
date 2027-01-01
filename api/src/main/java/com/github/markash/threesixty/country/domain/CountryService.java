package com.github.markash.threesixty.country.domain;

import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;

@Service
public class CountryService {

    private final CountryRepository repository;

    public CountryService(final CountryRepository repository) {
        this.repository = repository;
    }

    /** All countries ordered by common name. */
    public List<Country> findCountries() {
        return repository.findAll().stream()
                .sorted(Comparator.comparing(Country::getCommonName, Comparator.nullsLast(String::compareTo)))
                .toList();
    }
}
