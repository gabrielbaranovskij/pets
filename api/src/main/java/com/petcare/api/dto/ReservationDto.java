package com.petcare.api.dto;

import com.petcare.api.model.Message;
import com.petcare.api.model.Reservation;
import com.petcare.api.model.ReservationStatus;
import com.petcare.api.model.User;
import com.petcare.api.utils.Format;

public record ReservationDto(int id, String startTime, String endTime, double price, ReservationStatus status,
                             String comment, int petId, String petName, int ownerId, String ownerName,
                             int serviceId, String serviceTitle, int companyId, String companyName,
                             Integer caretakerId, String caretakerName, int unreadMessages) {

    public static ReservationDto from(Reservation reservation, User viewer) {
        var service = reservation.getService();
        var caretaker = reservation.getCaretaker();
        return new ReservationDto(reservation.getId(), Format.dateTime(reservation.getStartTime()),
                Format.dateTime(reservation.getEndTime()), reservation.getPrice(), reservation.getStatus(),
                reservation.getComment(), reservation.getPet().getId(), reservation.getPet().getName(),
                reservation.getPetOwner().getId(), Format.fullName(reservation.getPetOwner()),
                service.getId(), service.getTitle(), service.getCompany().getId(), service.getCompany().getName(),
                caretaker == null ? null : caretaker.getId(), Format.fullName(caretaker),
                countUnread(reservation, viewer));
    }

    private static int countUnread(Reservation reservation, User viewer) {
        int unread = 0;
        for (Message message : reservation.getMessages()) {
            if (message.getSender().getId() != viewer.getId() && message.getReadAt() == null) {
                unread++;
            }
        }
        return unread;
    }
}
