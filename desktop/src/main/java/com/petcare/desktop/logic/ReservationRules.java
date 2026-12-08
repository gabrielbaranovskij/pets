package com.petcare.desktop.logic;

import com.petcare.desktop.model.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Requirement 9: which reservation status changes are allowed and for whom
 * (same table as "Allowed status changes" in docs/api-contract.md).
 * The administrator may do every change from the table.
 */
public class ReservationRules {

    public static boolean canChange(ReservationStatus from, ReservationStatus to, User user) {
        boolean owner = user instanceof PetOwner;
        boolean caretaker = user instanceof Caretaker;
        boolean manager = user instanceof CompanyManager;
        boolean admin = user instanceof Administrator;

        if (from == ReservationStatus.PENDING
                && (to == ReservationStatus.CONFIRMED || to == ReservationStatus.REJECTED)) {
            return caretaker || manager || admin;
        }
        if ((from == ReservationStatus.PENDING || from == ReservationStatus.CONFIRMED)
                && to == ReservationStatus.CANCELLED) {
            return owner || caretaker || manager || admin;
        }
        if (from == ReservationStatus.CONFIRMED && to == ReservationStatus.IN_PROGRESS) {
            return caretaker || admin;
        }
        if (from == ReservationStatus.IN_PROGRESS && to == ReservationStatus.COMPLETED) {
            return caretaker || admin;
        }
        return false;
    }

    /** Statuses this user may move the reservation to (fills the status ComboBox). */
    public static List<ReservationStatus> nextStatuses(ReservationStatus from, User user) {
        List<ReservationStatus> result = new ArrayList<>();
        for (ReservationStatus to : ReservationStatus.values()) {
            if (canChange(from, to, user)) {
                result.add(to);
            }
        }
        return result;
    }
}
