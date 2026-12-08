package com.petcare.api.controllers;

import com.petcare.api.dto.PetDto;
import com.petcare.api.logic.TokenStore;
import com.petcare.api.model.Pet;
import com.petcare.api.model.PetOwner;
import com.petcare.api.repositories.PetRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;

@RestController
public class PetController {

    private final PetRepository petRepository;
    private final TokenStore tokenStore;

    public PetController(PetRepository petRepository, TokenStore tokenStore) {
        this.petRepository = petRepository;
        this.tokenStore = tokenStore;
    }

    @GetMapping("/pets")
    public List<PetDto> myPets(@RequestHeader(value = "Authorization", required = false) String token) {
        PetOwner owner = tokenStore.currentOwner(token);
        List<PetDto> pets = new ArrayList<>();
        for (Pet pet : petRepository.findByOwnerId(owner.getId())) {
            pets.add(PetDto.from(pet));
        }
        return pets;
    }

    @PostMapping("/pets")
    @ResponseStatus(HttpStatus.CREATED)
    public PetDto create(@RequestHeader(value = "Authorization", required = false) String token,
                         @RequestBody PetDto request) {
        PetOwner owner = tokenStore.currentOwner(token);
        requireValid(request);
        Pet pet = new Pet();
        pet.setOwner(owner);
        copyFields(request, pet);
        return PetDto.from(petRepository.save(pet));
    }

    @PutMapping("/pets/{id}")
    public PetDto update(@RequestHeader(value = "Authorization", required = false) String token,
                         @PathVariable int id, @RequestBody PetDto request) {
        PetOwner owner = tokenStore.currentOwner(token);
        requireValid(request);
        Pet pet = findOwnPet(owner, id);
        copyFields(request, pet);
        return PetDto.from(petRepository.save(pet));
    }

    @DeleteMapping("/pets/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@RequestHeader(value = "Authorization", required = false) String token, @PathVariable int id) {
        PetOwner owner = tokenStore.currentOwner(token);
        Pet pet = findOwnPet(owner, id);
        if (!pet.getReservations().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This pet has reservations and cannot be deleted");
        }
        petRepository.delete(pet);
    }

    public Pet findOwnPet(PetOwner owner, int petId) {
        Pet pet = petRepository.findById(petId).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pet not found"));
        if (pet.getOwner().getId() != owner.getId()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This is not your pet");
        }
        return pet;
    }

    private void requireValid(PetDto request) {
        if (request.name() == null || request.name().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Pet name is required");
        }
        if (request.species() == null || request.size() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Pet species and size are required");
        }
    }

    private void copyFields(PetDto from, Pet to) {
        to.setName(from.name());
        to.setSpecies(from.species());
        to.setSize(from.size());
        to.setBreed(from.breed());
        to.setBirthDate(from.birthDate());
        to.setNotes(from.notes());
    }
}
