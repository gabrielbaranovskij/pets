package com.petcare.desktop.hibernate;

/**
 * A database operation failed. The message says which operation and why.
 */
public class DataAccessException extends RuntimeException {

    public DataAccessException(String operation, Class<?> type, Throwable cause) {
        super(operation + " " + type.getSimpleName() + " failed: " + rootMessage(cause), cause);
    }

    public DataAccessException(String message) {
        super(message);
    }

    /** The deepest cause usually holds the real reason (e.g. the MySQL error text). */
    public static String rootMessage(Throwable error) {
        while (error.getCause() != null && error.getCause() != error) {
            error = error.getCause();
        }
        return error.getMessage() == null ? error.getClass().getSimpleName() : error.getMessage();
    }
}
