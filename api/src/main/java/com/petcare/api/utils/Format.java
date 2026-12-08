package com.petcare.api.utils;

import com.petcare.api.model.User;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

public final class Format {

    private Format() {
    }

    // The contract uses "2026-12-10T09:00" (no seconds)
    public static String dateTime(LocalDateTime value) {
        return value == null ? null : value.truncatedTo(ChronoUnit.MINUTES).toString();
    }

    public static String fullName(User user) {
        return user == null ? null : user.getName() + " " + user.getSurname();
    }
}
