package com.github.markash.threesixty.country.domain;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.rest.core.annotation.RepositoryRestResource;

@RepositoryRestResource(exported = false)
public interface CountryRepository extends JpaRepository<Country, String>, JpaSpecificationExecutor<Country> {
}
