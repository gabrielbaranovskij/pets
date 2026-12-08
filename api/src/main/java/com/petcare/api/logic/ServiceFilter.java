package com.petcare.api.logic;

import com.petcare.api.model.PetSize;
import com.petcare.api.model.PetSpecies;
import com.petcare.api.model.ServiceLocation;
import com.petcare.api.model.ServiceType;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.time.LocalTime;

// Query parameters of GET /services/search; every one is optional
public record ServiceFilter(
        ServiceType type,
        Double minPrice,
        Double maxPrice,
        String city,
        Double lat,
        Double lon,
        Double maxDistanceKm,
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
        @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime time,
        PetSpecies species,
        PetSize size,
        Integer maxDuration,
        Double minRating,
        ServiceLocation location,
        Boolean availableOnly,
        String sort) {
}
