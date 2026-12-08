package com.petcare.api.controllers;

import com.petcare.api.dto.ServiceDto;
import com.petcare.api.dto.SlotDto;
import com.petcare.api.logic.FreeSlotCalculator;
import com.petcare.api.logic.ServiceFilter;
import com.petcare.api.logic.ServiceSearch;
import com.petcare.api.logic.TokenStore;
import com.petcare.api.model.PetService;
import com.petcare.api.repositories.PetServiceRepository;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;

@RestController
public class ServiceController {

    private final PetServiceRepository petServiceRepository;
    private final ServiceSearch serviceSearch;
    private final FreeSlotCalculator freeSlotCalculator;
    private final TokenStore tokenStore;

    public ServiceController(PetServiceRepository petServiceRepository, ServiceSearch serviceSearch,
                             FreeSlotCalculator freeSlotCalculator, TokenStore tokenStore) {
        this.petServiceRepository = petServiceRepository;
        this.serviceSearch = serviceSearch;
        this.freeSlotCalculator = freeSlotCalculator;
        this.tokenStore = tokenStore;
    }

    @GetMapping("/services/search")
    public List<ServiceDto> search(@RequestHeader(value = "Authorization", required = false) String token,
                                   ServiceFilter filter) {
        tokenStore.currentUser(token);
        return serviceSearch.search(filter);
    }

    @GetMapping("/services/{id}")
    public ServiceDto get(@RequestHeader(value = "Authorization", required = false) String token,
                          @PathVariable int id) {
        tokenStore.currentUser(token);
        return ServiceDto.from(findService(id), null);
    }

    @GetMapping("/services/{id}/free-slots")
    public List<SlotDto> freeSlots(@RequestHeader(value = "Authorization", required = false) String token,
                                   @PathVariable int id,
                                   @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        tokenStore.currentUser(token);
        return freeSlotCalculator.freeSlots(findService(id), date);
    }

    public PetService findService(int id) {
        return petServiceRepository.findById(id).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Service not found"));
    }
}
