package com.petcare.api.logic;

import com.petcare.api.model.CompanyManager;
import com.petcare.api.model.Reservation;
import com.petcare.api.model.ReservationStatus;
import com.petcare.api.model.User;
import com.petcare.api.repositories.ReservationRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Component
public class ReservationRules {

    private final ReservationRepository reservationRepository;

    public ReservationRules(ReservationRepository reservationRepository) {
        this.reservationRepository = reservationRepository;
    }

    public List<Reservation> reservationsOf(User user) {
        return switch (TokenStore.roleOf(user)) {
            case TokenStore.PET_OWNER -> reservationRepository.findByPetOwnerIdOrderByStartTimeDesc(user.getId());
            case TokenStore.CARETAKER -> reservationRepository.findByCaretakerIdOrderByStartTimeDesc(user.getId());
            case TokenStore.COMPANY_MANAGER -> reservationRepository.findByServiceCompanyIdOrderByStartTimeDesc(
                    ((CompanyManager) user).getCompany().getId());
            default -> reservationRepository.findAllByOrderByStartTimeDesc();
        };
    }

    public boolean canSee(User user, Reservation reservation) {
        return switch (TokenStore.roleOf(user)) {
            case TokenStore.PET_OWNER -> reservation.getPetOwner().getId() == user.getId();
            case TokenStore.CARETAKER ->
                    reservation.getCaretaker() != null && reservation.getCaretaker().getId() == user.getId();
            case TokenStore.COMPANY_MANAGER -> reservation.getService().getCompany().getId()
                    == ((CompanyManager) user).getCompany().getId();
            default -> true;
        };
    }

    // 404 when it does not exist, 403 when this user may not see it
    public Reservation findVisible(User user, int reservationId) {
        Reservation reservation = reservationRepository.findById(reservationId).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Reservation not found"));
        if (!canSee(user, reservation)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This is not your reservation");
        }
        return reservation;
    }

    public void checkStatusChange(User user, ReservationStatus from, ReservationStatus to) {
        if (!isStatusChangeAllowed(TokenStore.roleOf(user), from, to)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Status cannot be changed from " + from + " to " + to);
        }
    }

    private boolean isStatusChangeAllowed(String role, ReservationStatus from, ReservationStatus to) {
        boolean isOwner = role.equals(TokenStore.PET_OWNER);
        boolean isCaretaker = role.equals(TokenStore.CARETAKER);
        boolean isManager = role.equals(TokenStore.COMPANY_MANAGER);

        if (from == ReservationStatus.PENDING && (to == ReservationStatus.CONFIRMED || to == ReservationStatus.REJECTED)) {
            return isCaretaker || isManager;
        }
        if ((from == ReservationStatus.PENDING || from == ReservationStatus.CONFIRMED) && to == ReservationStatus.CANCELLED) {
            return isOwner || isCaretaker || isManager;
        }
        if (from == ReservationStatus.CONFIRMED && to == ReservationStatus.IN_PROGRESS) {
            return isCaretaker;
        }
        if (from == ReservationStatus.IN_PROGRESS && to == ReservationStatus.COMPLETED) {
            return isCaretaker;
        }
        return false;
    }
}
