package com.petcare.api.repositories;

import com.petcare.api.model.Reservation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ReservationRepository extends JpaRepository<Reservation, Integer> {
    List<Reservation> findAllByOrderByStartTimeDesc();

    List<Reservation> findByPetOwnerIdOrderByStartTimeDesc(int ownerId);

    List<Reservation> findByCaretakerIdOrderByStartTimeDesc(int caretakerId);

    List<Reservation> findByServiceCompanyIdOrderByStartTimeDesc(int companyId);

    List<Reservation> findByCaretakerIdAndStartTimeLessThanAndEndTimeGreaterThan(
            int caretakerId, LocalDateTime before, LocalDateTime after);

    Optional<Reservation> findByReportId(int reportId);
}
