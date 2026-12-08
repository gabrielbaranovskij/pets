package com.petcare.api.logic;

import com.petcare.api.dto.SlotDto;
import com.petcare.api.model.Caretaker;
import com.petcare.api.model.PetService;
import com.petcare.api.model.Reservation;
import com.petcare.api.model.ReservationStatus;
import com.petcare.api.model.TimeOff;
import com.petcare.api.model.WorkBreak;
import com.petcare.api.model.WorkDay;
import com.petcare.api.repositories.ReservationRepository;
import com.petcare.api.utils.Format;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Component
public class FreeSlotCalculator {

    private final ReservationRepository reservationRepository;

    public FreeSlotCalculator(ReservationRepository reservationRepository) {
        this.reservationRepository = reservationRepository;
    }

    public List<SlotDto> freeSlots(PetService service, LocalDate date) {
        List<SlotDto> slots = new ArrayList<>();
        for (Caretaker caretaker : service.getCaretakers()) {
            slots.addAll(freeSlotsOfCaretaker(service, caretaker, date));
        }
        return slots;
    }

    public boolean isFree(PetService service, int caretakerId, LocalDateTime start) {
        for (SlotDto slot : freeSlots(service, start.toLocalDate())) {
            if (slot.caretakerId() == caretakerId && slot.start().equals(Format.dateTime(start))) {
                return true;
            }
        }
        return false;
    }

    private List<SlotDto> freeSlotsOfCaretaker(PetService service, Caretaker caretaker, LocalDate date) {
        List<SlotDto> slots = new ArrayList<>();
        WorkDay workDay = findWorkDay(caretaker, date);
        if (workDay == null || hasTimeOff(caretaker, date) || service.getDurationMinutes() <= 0) {
            return slots;
        }
        List<Reservation> busy = reservationsOnDay(caretaker, date);
        int capacity = Math.max(1, caretaker.getMaxConcurrentPets());
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime workEnd = date.atTime(workDay.getEndTime());
        LocalDateTime start = date.atTime(workDay.getStartTime());

        while (!start.plusMinutes(service.getDurationMinutes()).isAfter(workEnd)) {
            LocalDateTime end = start.plusMinutes(service.getDurationMinutes());
            boolean usable = !start.isBefore(now)
                    && !overlapsBreak(workDay, start, end)
                    && countOverlapping(busy, start, end) < capacity;
            if (usable) {
                slots.add(new SlotDto(Format.dateTime(start), Format.dateTime(end), caretaker.getId(),
                        Format.fullName(caretaker)));
            }
            start = end;
        }
        return slots;
    }

    private WorkDay findWorkDay(Caretaker caretaker, LocalDate date) {
        for (WorkDay workDay : caretaker.getWorkDays()) {
            if (workDay.getDayOfWeek() == date.getDayOfWeek()) {
                return workDay;
            }
        }
        return null;
    }

    private boolean hasTimeOff(Caretaker caretaker, LocalDate date) {
        for (TimeOff timeOff : caretaker.getTimeOffs()) {
            if (!date.isBefore(timeOff.getStartDate()) && !date.isAfter(timeOff.getEndDate())) {
                return true;
            }
        }
        return false;
    }

    private boolean overlapsBreak(WorkDay workDay, LocalDateTime start, LocalDateTime end) {
        for (WorkBreak workBreak : workDay.getBreaks()) {
            LocalDateTime breakStart = start.toLocalDate().atTime(workBreak.getStartTime());
            LocalDateTime breakEnd = start.toLocalDate().atTime(workBreak.getEndTime());
            if (start.isBefore(breakEnd) && end.isAfter(breakStart)) {
                return true;
            }
        }
        return false;
    }

    private List<Reservation> reservationsOnDay(Caretaker caretaker, LocalDate date) {
        List<Reservation> active = new ArrayList<>();
        List<Reservation> all = reservationRepository.findByCaretakerIdAndStartTimeLessThanAndEndTimeGreaterThan(
                caretaker.getId(), date.plusDays(1).atStartOfDay(), date.atStartOfDay());
        for (Reservation reservation : all) {
            ReservationStatus status = reservation.getStatus();
            if (status != ReservationStatus.CANCELLED && status != ReservationStatus.REJECTED) {
                active.add(reservation);
            }
        }
        return active;
    }

    private int countOverlapping(List<Reservation> reservations, LocalDateTime start, LocalDateTime end) {
        int count = 0;
        for (Reservation reservation : reservations) {
            if (reservation.getStartTime().isBefore(end) && reservation.getEndTime().isAfter(start)) {
                count++;
            }
        }
        return count;
    }
}
