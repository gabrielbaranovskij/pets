package com.petcare.api.dto;

public record LoginResponse(String token, int id, String username, String name, String surname, String role) {
}
