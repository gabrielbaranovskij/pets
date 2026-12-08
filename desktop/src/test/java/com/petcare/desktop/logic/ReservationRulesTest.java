package com.petcare.desktop.logic;

import com.petcare.desktop.model.*;
import org.junit.jupiter.api.Test;

import java.util.List;

import static com.petcare.desktop.model.ReservationStatus.*;
import static org.junit.jupiter.api.Assertions.*;

class ReservationRulesTest {

    private final User owner = new PetOwner();
    private final User caretaker = new Caretaker();
    private final User manager = new CompanyManager();
    private final User admin = new Administrator();

    @Test
    void contractTable() {
        assertTrue(ReservationRules.canChange(PENDING, CONFIRMED, manager));
        assertTrue(ReservationRules.canChange(PENDING, REJECTED, caretaker));
        assertFalse(ReservationRules.canChange(PENDING, CONFIRMED, owner));
        assertTrue(ReservationRules.canChange(CONFIRMED, CANCELLED, owner));
        assertTrue(ReservationRules.canChange(PENDING, CANCELLED, manager));
        assertTrue(ReservationRules.canChange(CONFIRMED, IN_PROGRESS, caretaker));
        assertFalse(ReservationRules.canChange(CONFIRMED, IN_PROGRESS, manager));
        assertTrue(ReservationRules.canChange(IN_PROGRESS, COMPLETED, caretaker));
        assertFalse(ReservationRules.canChange(IN_PROGRESS, CANCELLED, caretaker));
        assertFalse(ReservationRules.canChange(COMPLETED, PENDING, admin));
        assertTrue(ReservationRules.canChange(IN_PROGRESS, COMPLETED, admin));
    }

    @Test
    void nextStatusesForTheComboBox() {
        assertEquals(List.of(CONFIRMED, CANCELLED, REJECTED), ReservationRules.nextStatuses(PENDING, manager));
        assertEquals(List.of(CANCELLED), ReservationRules.nextStatuses(CONFIRMED, manager));
        assertEquals(List.of(), ReservationRules.nextStatuses(COMPLETED, admin));
    }
}
