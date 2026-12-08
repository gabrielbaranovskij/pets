package com.petcare.api.controllers;

import com.petcare.api.dto.LoginRequest;
import com.petcare.api.dto.LoginResponse;
import com.petcare.api.logic.TokenStore;
import com.petcare.api.model.User;
import com.petcare.api.repositories.UserRepository;
import com.petcare.api.utils.PasswordUtils;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class LoginController {

    private final UserRepository userRepository;
    private final TokenStore tokenStore;

    public LoginController(UserRepository userRepository, TokenStore tokenStore) {
        this.userRepository = userRepository;
        this.tokenStore = tokenStore;
    }

    @PostMapping("/validateUser")
    public LoginResponse validateUser(@RequestBody LoginRequest request) {
        User user = findUserWithPassword(request);
        if (user.isBlocked()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "User is blocked");
        }
        String token = tokenStore.createToken(user);
        return new LoginResponse(token, user.getId(), user.getUsername(), user.getName(), user.getSurname(),
                TokenStore.roleOf(user));
    }

    private User findUserWithPassword(LoginRequest request) {
        if (request.login() == null || request.password() == null) {
            throw wrongLogin();
        }
        User user = userRepository.findByUsername(request.login()).orElseThrow(this::wrongLogin);
        if (!PasswordUtils.verify(request.password(), user.getPasswordHash())) {
            throw wrongLogin();
        }
        return user;
    }

    private ResponseStatusException wrongLogin() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Wrong login or password");
    }
}
