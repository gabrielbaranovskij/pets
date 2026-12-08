package com.petcare.desktop.logic;

import com.petcare.desktop.controllers.LoginController;
import com.petcare.desktop.hibernate.CustomHibernate;
import com.petcare.desktop.hibernate.DatabaseConnection;
import com.petcare.desktop.model.*;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DemoDataTest {

    private static DatabaseConnection connection;
    private static CustomHibernate db;

    @BeforeAll
    static void createDemoData() {
        connection = new DatabaseConnection("PetCareTest");
        connection.connect();
        db = new CustomHibernate(connection);
        assertTrue(DemoData.createIfEmpty(db));
        assertFalse(DemoData.createIfEmpty(db), "second start does not add the data again");
    }

    @AfterAll
    static void close() {
        connection.disconnect();
    }

    @Test
    void contractUsersCanOrCannotLogIn() {
        assertInstanceOf(Administrator.class, LoginController.checkLogin(db, "admin", "admin"));
        assertInstanceOf(CompanyManager.class, LoginController.checkLogin(db, "manager", "manager"));
        assertThrows(IllegalArgumentException.class, () -> LoginController.checkLogin(db, "admin", "wrong"));
        assertTrue(assertThrows(IllegalArgumentException.class,
                () -> LoginController.checkLogin(db, "blocked", "blocked")).getMessage().contains("blocked"));
        assertTrue(assertThrows(IllegalArgumentException.class,
                () -> LoginController.checkLogin(db, "owner", "owner")).getMessage().contains("Android"));
        assertThrows(IllegalArgumentException.class, () -> LoginController.checkLogin(db, "caretaker", "caretaker"));
    }

    @Test
    void caretakerScheduleAndPets() {
        Caretaker caretaker = (Caretaker) db.findUserByUsername("caretaker");
        assertEquals(2, caretaker.getMaxConcurrentPets());
        assertEquals("Happy Paws", caretaker.getCompany().getName());
        assertEquals(5, caretaker.getWorkDays().size());
        assertEquals(DayOfWeek.MONDAY, caretaker.getWorkDays().get(0).getDayOfWeek());
        assertEquals(1, caretaker.getWorkDays().get(0).getBreaks().size());

        PetOwner owner = (PetOwner) db.findUserByUsername("owner");
        List<Pet> pets = owner.getPets();
        assertEquals("Rex", pets.get(0).getName());
        assertEquals(PetSize.LARGE, pets.get(0).getSize());
        assertEquals("Murka", pets.get(1).getName());
        assertEquals(PetSize.SMALL, pets.get(1).getSize());
    }

    @Test
    void everyScreenHasData() {
        Company company = ((CompanyManager) db.findUserByUsername("manager")).getCompany();
        assertEquals(3, db.getServices(company).size());
        assertEquals(1, db.getReservations(company, ReservationStatus.COMPLETED, null).size());
        assertEquals(1, db.getReservations(company, ReservationStatus.PENDING, null).size());
        assertEquals(2, db.getReviews(company).size());
        assertEquals(1, db.getTopLevelComments(company).size());
        assertEquals(1, db.getTopLevelComments(company).get(0).getReplies().get(0).getReplies().size());
        assertEquals(5.0, db.findById(Company.class, company.getId()).getRating());
    }
}
