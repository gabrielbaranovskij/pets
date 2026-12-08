package com.petcare.desktop.logic;

import com.petcare.desktop.logic.FreeSlotCalculator.FreeSlot;
import com.petcare.desktop.model.*;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class FreeSlotCalculatorTest {

    private static final LocalDate MONDAY = LocalDate.of(2030, 1, 7);
    private static final LocalDateTime LONG_AGO = LocalDateTime.of(2000, 1, 1, 0, 0);

    /** Caretaker works Monday 09:00-17:00 with a break 12:00-13:00; the service takes 60 minutes. */
    private static PetService service(int maxPets) {
        Caretaker caretaker = new Caretaker();
        caretaker.setId(1);
        caretaker.setMaxConcurrentPets(maxPets);
        WorkDay monday = new WorkDay();
        monday.setDayOfWeek(DayOfWeek.MONDAY);
        monday.setStartTime(LocalTime.of(9, 0));
        monday.setEndTime(LocalTime.of(17, 0));
        WorkBreak lunch = new WorkBreak();
        lunch.setStartTime(LocalTime.of(12, 0));
        lunch.setEndTime(LocalTime.of(13, 0));
        monday.addBreak(lunch);
        caretaker.addWorkDay(monday);
        PetService service = new PetService();
        service.setDurationMinutes(60);
        service.getCaretakers().add(caretaker);
        return service;
    }

    private static List<String> startTimes(List<FreeSlot> slots) {
        List<String> times = new ArrayList<>();
        for (FreeSlot slot : slots) {
            times.add(slot.start().toLocalTime().toString());
        }
        return times;
    }

    private static Reservation reservation(Caretaker caretaker, int hour, ReservationStatus status) {
        Reservation reservation = new Reservation();
        reservation.setCaretaker(caretaker);
        reservation.setStartTime(MONDAY.atTime(hour, 0));
        reservation.setEndTime(MONDAY.atTime(hour + 1, 0));
        reservation.setStatus(status);
        return reservation;
    }

    @Test
    void workHoursWithoutTheBreak() {
        List<FreeSlot> slots = FreeSlotCalculator.findFreeSlots(service(1), MONDAY, List.of(), LONG_AGO);
        assertEquals(List.of("09:00", "10:00", "11:00", "13:00", "14:00", "15:00", "16:00"), startTimes(slots));
    }

    @Test
    void noWorkDayMeansNoSlots() {
        assertTrue(FreeSlotCalculator.findFreeSlots(service(1), MONDAY.plusDays(1), List.of(), LONG_AGO).isEmpty());
    }

    @Test
    void timeOffAndPastSlotsAreSkipped() {
        PetService service = service(1);
        assertEquals(List.of("15:00", "16:00"), startTimes(
                FreeSlotCalculator.findFreeSlots(service, MONDAY, List.of(), MONDAY.atTime(14, 30))));

        TimeOff vacation = new TimeOff();
        vacation.setStartDate(MONDAY.minusDays(2));
        vacation.setEndDate(MONDAY);
        service.getCaretakers().get(0).addTimeOff(vacation);
        assertTrue(FreeSlotCalculator.findFreeSlots(service, MONDAY, List.of(), LONG_AGO).isEmpty());
    }

    @Test
    void fullCaretakerSlotsAreDroppedButCancelledReservationsDoNotCount() {
        PetService service = service(2);
        Caretaker caretaker = service.getCaretakers().get(0);
        List<Reservation> reservations = List.of(
                reservation(caretaker, 9, ReservationStatus.CONFIRMED),
                reservation(caretaker, 9, ReservationStatus.PENDING),
                reservation(caretaker, 10, ReservationStatus.CONFIRMED),
                reservation(caretaker, 11, ReservationStatus.CANCELLED),
                reservation(caretaker, 11, ReservationStatus.REJECTED));
        List<String> times = startTimes(FreeSlotCalculator.findFreeSlots(service, MONDAY, reservations, LONG_AGO));
        assertFalse(times.contains("09:00"), "2 pets at 09:00 = full");
        assertTrue(times.contains("10:00"), "1 of 2 places taken");
        assertTrue(times.contains("11:00"), "cancelled and rejected do not count");
    }
}
