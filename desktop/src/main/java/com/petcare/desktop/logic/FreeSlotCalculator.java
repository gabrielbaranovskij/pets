package com.petcare.desktop.logic;

import com.petcare.desktop.model.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Requirement 8: free calendar slots of a service on one day.
 * Rules (same as "Free slot rules" in docs/api-contract.md):
 * for every caretaker of the service take the work day of that weekday, skip the day if a time off covers it,
 * cut the work hours into slots of the service duration, drop slots that overlap a break or are in the past,
 * drop slots where the caretaker already has maxConcurrentPets (at least 1) overlapping active reservations.
 */
public class FreeSlotCalculator {

    public record FreeSlot(LocalDateTime start, LocalDateTime end, Caretaker caretaker) {
        @Override
        public String toString() {
            return start.toLocalTime() + " - " + end.toLocalTime() + "   " + caretaker.getName() + " "
                    + caretaker.getSurname();
        }
    }

    /**
     * @param reservations reservations of that day (any caretaker, any status); the rest is filtered here
     * @param now          slots that start before this moment are not free any more
     */
    public static List<FreeSlot> findFreeSlots(PetService service, LocalDate date, List<Reservation> reservations,
                                               LocalDateTime now) {
        List<FreeSlot> slots = new ArrayList<>();
        if (service.getDurationMinutes() <= 0) {
            return slots;
        }
        for (Caretaker caretaker : service.getCaretakers()) {
            if (isOnTimeOff(caretaker, date)) {
                continue;
            }
            for (WorkDay workDay : caretaker.getWorkDays()) {
                if (workDay.getDayOfWeek() == date.getDayOfWeek()) {
                    addSlotsOfWorkDay(slots, service, caretaker, workDay, date, reservations, now);
                }
            }
        }
        return slots;
    }

    private static void addSlotsOfWorkDay(List<FreeSlot> slots, PetService service, Caretaker caretaker,
                                          WorkDay workDay, LocalDate date, List<Reservation> reservations,
                                          LocalDateTime now) {
        LocalDateTime start = date.atTime(workDay.getStartTime());
        LocalDateTime workEnd = date.atTime(workDay.getEndTime());
        while (!start.plusMinutes(service.getDurationMinutes()).isAfter(workEnd)) {
            LocalDateTime end = start.plusMinutes(service.getDurationMinutes());
            boolean free = !start.isBefore(now)
                    && !overlapsBreak(workDay, start.toLocalTime(), end.toLocalTime())
                    && !caretakerIsFull(caretaker, start, end, reservations);
            if (free) {
                slots.add(new FreeSlot(start, end, caretaker));
            }
            start = end;
        }
    }

    private static boolean isOnTimeOff(Caretaker caretaker, LocalDate date) {
        for (TimeOff timeOff : caretaker.getTimeOffs()) {
            if (!date.isBefore(timeOff.getStartDate()) && !date.isAfter(timeOff.getEndDate())) {
                return true;
            }
        }
        return false;
    }

    private static boolean overlapsBreak(WorkDay workDay, LocalTime start, LocalTime end) {
        for (WorkBreak workBreak : workDay.getBreaks()) {
            if (start.isBefore(workBreak.getEndTime()) && workBreak.getStartTime().isBefore(end)) {
                return true;
            }
        }
        return false;
    }

    private static boolean caretakerIsFull(Caretaker caretaker, LocalDateTime start, LocalDateTime end,
                                           List<Reservation> reservations) {
        int limit = Math.max(1, caretaker.getMaxConcurrentPets());
        int overlapping = 0;
        for (Reservation reservation : reservations) {
            boolean sameCaretaker = reservation.getCaretaker() != null
                    && reservation.getCaretaker().getId() == caretaker.getId();
            boolean active = reservation.getStatus() != ReservationStatus.CANCELLED
                    && reservation.getStatus() != ReservationStatus.REJECTED;
            boolean overlaps = reservation.getStartTime().isBefore(end) && start.isBefore(reservation.getEndTime());
            if (sameCaretaker && active && overlaps) {
                overlapping++;
            }
        }
        return overlapping >= limit;
    }
}
