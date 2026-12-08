package com.petcare.api.controllers;

import com.petcare.api.dto.ReservationDto;
import com.petcare.api.logic.FreeSlotCalculator;
import com.petcare.api.logic.ReservationRules;
import com.petcare.api.logic.TokenStore;
import com.petcare.api.model.Caretaker;
import com.petcare.api.model.Pet;
import com.petcare.api.model.PetOwner;
import com.petcare.api.model.PetService;
import com.petcare.api.model.Reservation;
import com.petcare.api.model.ReservationStatus;
import com.petcare.api.model.User;
import com.petcare.api.repositories.ReservationRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@RestController
public class ReservationController {

    public record NewReservation(Integer serviceId, Integer petId, LocalDateTime startTime, Integer caretakerId,
                                 String comment) {
    }

    public record NewStatus(ReservationStatus status) {
    }

    private final ReservationRepository reservationRepository;
    private final ReservationRules reservationRules;
    private final FreeSlotCalculator freeSlotCalculator;
    private final ServiceController serviceController;
    private final PetController petController;
    private final TokenStore tokenStore;

    public ReservationController(ReservationRepository reservationRepository, ReservationRules reservationRules,
                                 FreeSlotCalculator freeSlotCalculator, ServiceController serviceController,
                                 PetController petController, TokenStore tokenStore) {
        this.reservationRepository = reservationRepository;
        this.reservationRules = reservationRules;
        this.freeSlotCalculator = freeSlotCalculator;
        this.serviceController = serviceController;
        this.petController = petController;
        this.tokenStore = tokenStore;
    }

    @GetMapping("/reservations")
    public List<ReservationDto> mine(@RequestHeader(value = "Authorization", required = false) String token) {
        User user = tokenStore.currentUser(token);
        List<ReservationDto> reservations = new ArrayList<>();
        for (Reservation reservation : reservationRules.reservationsOf(user)) {
            reservations.add(ReservationDto.from(reservation, user));
        }
        return reservations;
    }

    @GetMapping("/reservations/{id}")
    public ReservationDto get(@RequestHeader(value = "Authorization", required = false) String token,
                              @PathVariable int id) {
        User user = tokenStore.currentUser(token);
        return ReservationDto.from(reservationRules.findVisible(user, id), user);
    }

    @PostMapping("/reservations")
    @ResponseStatus(HttpStatus.CREATED)
    public ReservationDto create(@RequestHeader(value = "Authorization", required = false) String token,
                                 @RequestBody NewReservation request) {
        PetOwner owner = tokenStore.currentOwner(token);
        if (request.serviceId() == null || request.petId() == null || request.startTime() == null
                || request.caretakerId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "serviceId, petId, startTime and caretakerId are required");
        }
        PetService service = serviceController.findService(request.serviceId());
        Pet pet = petController.findOwnPet(owner, request.petId());
        checkServiceFitsPet(service, pet);
        Caretaker caretaker = findServiceCaretaker(service, request.caretakerId());
        if (!freeSlotCalculator.isFree(service, caretaker.getId(), request.startTime())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This time is not free for the chosen caretaker");
        }

        Reservation reservation = new Reservation();
        reservation.setPetOwner(owner);
        reservation.setPet(pet);
        reservation.setService(service);
        reservation.setCaretaker(caretaker);
        reservation.setStartTime(request.startTime());
        reservation.setEndTime(request.startTime().plusMinutes(service.getDurationMinutes()));
        reservation.setPrice(service.getPrice());
        reservation.setComment(request.comment());
        return ReservationDto.from(reservationRepository.save(reservation), owner);
    }

    @PutMapping("/reservations/{id}/status")
    public ReservationDto changeStatus(@RequestHeader(value = "Authorization", required = false) String token,
                                       @PathVariable int id, @RequestBody NewStatus request) {
        User user = tokenStore.currentUser(token);
        Reservation reservation = reservationRules.findVisible(user, id);
        if (request.status() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "status is required");
        }
        reservationRules.checkStatusChange(user, reservation.getStatus(), request.status());
        reservation.changeStatus(request.status());
        return ReservationDto.from(reservationRepository.save(reservation), user);
    }

    private void checkServiceFitsPet(PetService service, Pet pet) {
        if (!service.isActive() || service.isTemporarilyUnavailable()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "This service is not available now");
        }
        if (!service.getAllowedSpecies().contains(pet.getSpecies())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "This service does not accept this species");
        }
        if (!service.getAllowedSizes().contains(pet.getSize())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "This service does not accept this pet size");
        }
    }

    private Caretaker findServiceCaretaker(PetService service, int caretakerId) {
        for (Caretaker caretaker : service.getCaretakers()) {
            if (caretaker.getId() == caretakerId) {
                return caretaker;
            }
        }
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "This caretaker does not provide this service");
    }
}
