package com.example.petcare.model;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class Pet {
    private int id;
    private String name;
    private String species;
    private String size;
    private String breed;
    private String birthDate;
    private String notes;

    @Override
    public String toString() {
        return name + " (" + species + ", " + size + ")";
    }
}
