package com.petcare.desktop.utils;

import java.time.LocalTime;
import java.time.format.DateTimeParseException;

/**
 * Reads values typed into form fields. Wrong input throws IllegalArgumentException
 * with a message for the user; controllers show it in an error popup.
 */
public class Input {

    public static String required(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " is required.");
        }
        return value.trim();
    }

    public static double parseDouble(String value, String fieldName, double min, double max) {
        double number;
        try {
            number = Double.parseDouble(required(value, fieldName).replace(',', '.'));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(fieldName + " must be a number.");
        }
        if (number < min || number > max) {
            throw new IllegalArgumentException(fieldName + " must be between " + min + " and " + max + ".");
        }
        return number;
    }

    public static int parseInt(String value, String fieldName, int min, int max) {
        int number;
        try {
            number = Integer.parseInt(required(value, fieldName));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(fieldName + " must be a whole number.");
        }
        if (number < min || number > max) {
            throw new IllegalArgumentException(fieldName + " must be between " + min + " and " + max + ".");
        }
        return number;
    }

    /** Like parseDouble, but an empty field means 0 (e.g. unknown coordinates). */
    public static double parseOptionalDouble(String value, String fieldName, double min, double max) {
        if (optional(value) == null) {
            return 0;
        }
        return parseDouble(value, fieldName, min, max);
    }

    /** Time typed as HH:mm, e.g. 09:00. */
    public static LocalTime parseTime(String value, String fieldName) {
        try {
            return LocalTime.parse(required(value, fieldName));
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException(fieldName + " must be a time like 09:00.");
        }
    }

    /** Empty text becomes null, so optional fields are not saved as "". */
    public static String optional(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
