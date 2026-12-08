package com.example.petcare.model;

import lombok.Getter;
import lombok.Setter;
import java.util.List;

@Getter
@Setter

public class Service {
    private int id;
    private String title;
    private String description;
    private String serviceType;
    private String location;
    private double price;
    private int durationMinutes;
    private List<String> allowedSpecies;
    private List<String> allowedSizes;
    private boolean available;
    private int companyId;
    private String companyName;
    private String city;
    private double rating;
    private int reservationCount;
    private Double distanceKm;
}
