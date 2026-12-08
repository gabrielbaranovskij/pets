package com.petcare.api.dto;

import com.petcare.api.model.Company;

public record CompanyDto(int id, String name, String companyCode, String website, String description,
                         String city, double rating) {

    public static CompanyDto from(Company company) {
        String city = company.getAddress() == null ? null : company.getAddress().getCity();
        return new CompanyDto(company.getId(), company.getName(), company.getCompanyCode(),
                company.getWebsite(), company.getDescription(), city, company.getRating());
    }
}
