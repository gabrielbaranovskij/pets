package com.petcare.api.repositories;

import com.petcare.api.model.Review;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReviewRepository extends JpaRepository<Review, Integer> {
    List<Review> findByReservationIdOrderById(int reservationId);

    boolean existsByReservationIdAndAuthorId(int reservationId, int authorId);
}
