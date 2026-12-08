package com.example.petcare.model;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class User {
    private int id;
    private String username;
    private String name;
    private String surname;
    private String role;
    private String token;
}
