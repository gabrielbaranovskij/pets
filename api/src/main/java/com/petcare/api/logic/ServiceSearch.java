package com.petcare.api.logic;

import com.petcare.api.dto.ServiceDto;
import com.petcare.api.dto.SlotDto;
import com.petcare.api.model.Address;
import com.petcare.api.model.PetService;
import com.petcare.api.repositories.PetServiceRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Component
public class ServiceSearch {

    private static final double EARTH_RADIUS_KM = 6371;

    private final PetServiceRepository petServiceRepository;
    private final FreeSlotCalculator freeSlotCalculator;

    public ServiceSearch(PetServiceRepository petServiceRepository, FreeSlotCalculator freeSlotCalculator) {
        this.petServiceRepository = petServiceRepository;
        this.freeSlotCalculator = freeSlotCalculator;
    }

    public List<ServiceDto> search(ServiceFilter filter) {
        List<ServiceDto> found = new ArrayList<>();
        for (PetService service : petServiceRepository.findAll()) {
            Double distanceKm = distanceKm(service, filter);
            if (matches(service, filter, distanceKm)) {
                found.add(ServiceDto.from(service, distanceKm));
            }
        }
        sort(found, filter.sort());
        return found;
    }

    private boolean matches(PetService service, ServiceFilter filter, Double distanceKm) {
        return matchesService(service, filter)
                && matchesCompany(service, filter, distanceKm)
                && matchesFreeSlot(service, filter);
    }

    private boolean matchesService(PetService service, ServiceFilter filter) {
        boolean availableOnly = filter.availableOnly() == null || filter.availableOnly();
        if (availableOnly && !ServiceDto.isAvailable(service)) {
            return false;
        }
        if (filter.type() != null && service.getServiceType() != filter.type()) {
            return false;
        }
        if (filter.location() != null && service.getLocation() != filter.location()) {
            return false;
        }
        if (filter.minPrice() != null && service.getPrice() < filter.minPrice()) {
            return false;
        }
        if (filter.maxPrice() != null && service.getPrice() > filter.maxPrice()) {
            return false;
        }
        if (filter.maxDuration() != null && service.getDurationMinutes() > filter.maxDuration()) {
            return false;
        }
        if (filter.species() != null && !service.getAllowedSpecies().contains(filter.species())) {
            return false;
        }
        return filter.size() == null || service.getAllowedSizes().contains(filter.size());
    }

    private boolean matchesCompany(PetService service, ServiceFilter filter, Double distanceKm) {
        Address address = service.getCompany().getAddress();
        if (filter.city() != null) {
            boolean sameCity = address != null && filter.city().equalsIgnoreCase(address.getCity());
            if (!sameCity) {
                return false;
            }
        }
        if (filter.minRating() != null && service.getCompany().getRating() < filter.minRating()) {
            return false;
        }
        if (filter.maxDistanceKm() != null) {
            return distanceKm != null && distanceKm <= filter.maxDistanceKm();
        }
        return true;
    }

    private boolean matchesFreeSlot(PetService service, ServiceFilter filter) {
        if (filter.date() == null) {
            return true;
        }
        for (SlotDto slot : freeSlotCalculator.freeSlots(service, filter.date())) {
            if (filter.time() == null || slot.start().endsWith("T" + filter.time().withSecond(0).withNano(0))) {
                return true;
            }
        }
        return false;
    }

    private Double distanceKm(PetService service, ServiceFilter filter) {
        Address address = service.getCompany().getAddress();
        if (filter.lat() == null || filter.lon() == null || address == null) {
            return null;
        }
        return haversineKm(filter.lat(), filter.lon(), address.getLatitude(), address.getLongitude());
    }

    private double haversineKm(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return EARTH_RADIUS_KM * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }

    private void sort(List<ServiceDto> services, String sort) {
        if (sort == null || sort.isBlank()) {
            return;
        }
        switch (sort) {
            case "price" -> services.sort(Comparator.comparingDouble(ServiceDto::price));
            case "distance" -> services.sort(
                    Comparator.comparing(ServiceDto::distanceKm, Comparator.nullsLast(Comparator.naturalOrder())));
            case "rating" -> services.sort(Comparator.comparingDouble(ServiceDto::rating).reversed());
            case "popularity" -> services.sort(Comparator.comparingInt(ServiceDto::reservationCount).reversed());
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "sort must be price, distance, rating or popularity");
        }
    }
}
