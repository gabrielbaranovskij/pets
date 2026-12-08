package com.petcare.api.dto;

import com.petcare.api.model.PetService;
import com.petcare.api.model.PetSize;
import com.petcare.api.model.PetSpecies;
import com.petcare.api.model.ServiceLocation;
import com.petcare.api.model.ServiceType;

import java.util.ArrayList;
import java.util.List;

public record ServiceDto(int id, String title, String description, ServiceType serviceType, ServiceLocation location,
                         double price, int durationMinutes, List<PetSpecies> allowedSpecies,
                         List<PetSize> allowedSizes, boolean available, int companyId, String companyName,
                         String city, double rating, int reservationCount, Double distanceKm) {

    public static ServiceDto from(PetService service, Double distanceKm) {
        var company = service.getCompany();
        String city = company.getAddress() == null ? null : company.getAddress().getCity();
        return new ServiceDto(service.getId(), service.getTitle(), service.getDescription(),
                service.getServiceType(), service.getLocation(), service.getPrice(), service.getDurationMinutes(),
                new ArrayList<>(service.getAllowedSpecies()), new ArrayList<>(service.getAllowedSizes()),
                isAvailable(service), company.getId(), company.getName(), city, company.getRating(),
                service.getReservations().size(), distanceKm);
    }

    public static boolean isAvailable(PetService service) {
        return service.isActive() && !service.isTemporarilyUnavailable();
    }
}
