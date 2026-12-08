package com.petcare.desktop.hibernate;

import com.petcare.desktop.model.Administrator;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ConnectionTest {

    @Test
    void connectDisconnectReconnect() {
        DatabaseConnection connection = new DatabaseConnection("PetCareTest");
        CustomHibernate db = new CustomHibernate(connection);
        assertFalse(connection.isConnected());
        assertEquals(DatabaseConnection.NOT_CONNECTED,
                assertThrows(IllegalStateException.class, () -> db.findAll(Administrator.class)).getMessage());

        connection.connect();
        assertTrue(connection.isConnected());
        assertEquals("jdbc:h2:mem:test;DB_CLOSE_DELAY=-1", connection.getUrl());
        Administrator admin = new Administrator();
        admin.setUsername("cycle-admin");
        db.create(admin);
        assertNotNull(db.findUserByUsername("cycle-admin"));

        connection.disconnect();
        assertFalse(connection.isConnected());
        assertEquals("", connection.getUrl());
        assertThrows(IllegalStateException.class, () -> db.create(new Administrator()));
        assertThrows(IllegalStateException.class, () -> db.update(admin));
        assertThrows(IllegalStateException.class, () -> db.delete(Administrator.class, admin.getId()));

        connection.connect();
        assertTrue(connection.isConnected());
        connection.disconnect();
    }

    @Test
    void failedConnectGivesAClearMessage() {
        DatabaseConnection connection = new DatabaseConnection("NoSuchUnit");
        IllegalStateException failure = assertThrows(IllegalStateException.class, connection::connect);
        assertTrue(failure.getMessage().contains("NoSuchUnit"), failure.getMessage());
        assertFalse(connection.isConnected());
    }
}
