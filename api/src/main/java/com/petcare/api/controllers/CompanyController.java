package com.petcare.api.controllers;

import com.petcare.api.dto.CompanyDto;
import com.petcare.api.dto.ServiceDto;
import com.petcare.api.logic.TokenStore;
import com.petcare.api.model.Company;
import com.petcare.api.model.PetService;
import com.petcare.api.repositories.CompanyRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;

@RestController
public class CompanyController {

    private final CompanyRepository companyRepository;
    private final TokenStore tokenStore;

    public CompanyController(CompanyRepository companyRepository, TokenStore tokenStore) {
        this.companyRepository = companyRepository;
        this.tokenStore = tokenStore;
    }

    @GetMapping("/companies")
    public List<CompanyDto> list(@RequestHeader(value = "Authorization", required = false) String token) {
        tokenStore.currentUser(token);
        List<CompanyDto> companies = new ArrayList<>();
        for (Company company : companyRepository.findAll()) {
            companies.add(CompanyDto.from(company));
        }
        return companies;
    }

    @GetMapping("/companies/{id}")
    public CompanyDto get(@RequestHeader(value = "Authorization", required = false) String token,
                          @PathVariable int id) {
        tokenStore.currentUser(token);
        return CompanyDto.from(findCompany(id));
    }

    @GetMapping("/companies/{id}/services")
    public List<ServiceDto> activeServices(@RequestHeader(value = "Authorization", required = false) String token,
                                           @PathVariable int id) {
        tokenStore.currentUser(token);
        List<ServiceDto> services = new ArrayList<>();
        for (PetService service : findCompany(id).getServices()) {
            if (service.isActive()) {
                services.add(ServiceDto.from(service, null));
            }
        }
        return services;
    }

    public Company findCompany(int id) {
        return companyRepository.findById(id).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Company not found"));
    }
}
