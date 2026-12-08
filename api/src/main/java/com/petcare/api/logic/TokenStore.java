package com.petcare.api.logic;

import com.petcare.api.model.Administrator;
import com.petcare.api.model.Caretaker;
import com.petcare.api.model.CompanyManager;
import com.petcare.api.model.PetOwner;
import com.petcare.api.model.User;
import com.petcare.api.repositories.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

// Tokens live in memory only: restarting the server logs everyone out.
@Component
public class TokenStore {

    public static final String PET_OWNER = "PET_OWNER";
    public static final String CARETAKER = "CARETAKER";
    public static final String COMPANY_MANAGER = "COMPANY_MANAGER";
    public static final String ADMINISTRATOR = "ADMINISTRATOR";

    private final Map<String, Integer> userIdByToken = new ConcurrentHashMap<>();
    private final UserRepository userRepository;

    public TokenStore(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public String createToken(User user) {
        String token = UUID.randomUUID().toString();
        userIdByToken.put(token, user.getId());
        return token;
    }

    // 401 when the token is missing or unknown, 403 when the user is blocked
    public User currentUser(String token) {
        Integer userId = token == null ? null : userIdByToken.get(token);
        if (userId == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Please log in again");
        }
        User user = userRepository.findById(userId).orElse(null);
        if (user == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User no longer exists, please log in again");
        }
        if (user.isBlocked()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "User is blocked");
        }
        return user;
    }

    public PetOwner currentOwner(String token) {
        User user = currentUser(token);
        if (!(user instanceof PetOwner owner)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only pet owners can do this");
        }
        return owner;
    }

    public static String roleOf(User user) {
        if (user instanceof PetOwner) {
            return PET_OWNER;
        }
        if (user instanceof Caretaker) {
            return CARETAKER;
        }
        if (user instanceof CompanyManager) {
            return COMPANY_MANAGER;
        }
        if (user instanceof Administrator) {
            return ADMINISTRATOR;
        }
        throw new IllegalStateException("Unknown user type: " + user.getClass().getName());
    }
}
