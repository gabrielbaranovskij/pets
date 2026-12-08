package com.petcare.desktop.hibernate;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;

/**
 * Opens and closes the connection to the database (Data > Connect / Disconnect).
 */
public class DatabaseConnection {

    public static final String NOT_CONNECTED = "Not connected to the database. Use Data > Connect.";

    private final String persistenceUnit;
    private EntityManagerFactory entityManagerFactory;

    public DatabaseConnection(String persistenceUnit) {
        this.persistenceUnit = persistenceUnit;
    }

    public void connect() {
        disconnect();
        try {
            entityManagerFactory = Persistence.createEntityManagerFactory(persistenceUnit);
        } catch (RuntimeException e) {
            throw new IllegalStateException(DataAccessException.rootMessage(e), e);
        }
    }

    public void disconnect() {
        if (entityManagerFactory != null && entityManagerFactory.isOpen()) {
            entityManagerFactory.close();
        }
        entityManagerFactory = null;
    }

    public boolean isConnected() {
        return entityManagerFactory != null && entityManagerFactory.isOpen();
    }

    public String getUrl() {
        if (!isConnected()) {
            return "";
        }
        return String.valueOf(entityManagerFactory.getProperties().get("jakarta.persistence.jdbc.url"));
    }

    public EntityManager createEntityManager() {
        if (!isConnected()) {
            throw new IllegalStateException(NOT_CONNECTED);
        }
        return entityManagerFactory.createEntityManager();
    }
}
