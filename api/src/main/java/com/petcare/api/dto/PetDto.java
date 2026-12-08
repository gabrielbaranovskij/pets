package com.petcare.api.dto;

import com.petcare.api.model.Pet;
import com.petcare.api.model.PetSize;
import com.petcare.api.model.PetSpecies;

import java.time.LocalDate;

public record PetDto(Integer id, String name, PetSpecies species, PetSize size, String breed, LocalDate birthDate,
                     String notes) {

    public static PetDto from(Pet pet) {
        return new PetDto(pet.getId(), pet.getName(), pet.getSpecies(), pet.getSize(), pet.getBreed(),
                pet.getBirthDate(), pet.getNotes());
    }
}
