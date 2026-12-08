package com.example.petcare.model;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class Company {
    private int id;
    private String name;
    private String companyCode;
    private String website;
    private String description;
    private String city;
    private double rating;
}
