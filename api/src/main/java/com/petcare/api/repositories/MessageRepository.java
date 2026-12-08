package com.petcare.api.repositories;

import com.petcare.api.model.Message;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MessageRepository extends JpaRepository<Message, Integer> {
    List<Message> findByReservationIdOrderById(int reservationId);
}
