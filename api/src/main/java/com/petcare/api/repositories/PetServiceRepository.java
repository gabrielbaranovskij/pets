package com.petcare.api.repositories;

import com.petcare.api.model.PetService;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PetServiceRepository extends JpaRepository<PetService, Integer> {
}
