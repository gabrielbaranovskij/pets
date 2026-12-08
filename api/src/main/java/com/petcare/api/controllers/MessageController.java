package com.petcare.api.controllers;

import com.petcare.api.dto.MessageDto;
import com.petcare.api.logic.ReservationRules;
import com.petcare.api.logic.TokenStore;
import com.petcare.api.model.Message;
import com.petcare.api.model.Reservation;
import com.petcare.api.model.User;
import com.petcare.api.repositories.MessageRepository;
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
public class MessageController {

    public record MessageText(String text) {
    }

    private final MessageRepository messageRepository;
    private final ReservationRules reservationRules;
    private final TokenStore tokenStore;

    public MessageController(MessageRepository messageRepository, ReservationRules reservationRules,
                             TokenStore tokenStore) {
        this.messageRepository = messageRepository;
        this.reservationRules = reservationRules;
        this.tokenStore = tokenStore;
    }

    @GetMapping("/reservations/{reservationId}/messages")
    public List<MessageDto> list(@RequestHeader(value = "Authorization", required = false) String token,
                                 @PathVariable int reservationId) {
        User user = tokenStore.currentUser(token);
        reservationRules.findVisible(user, reservationId);

        List<Message> messages = messageRepository.findByReservationIdOrderById(reservationId);
        List<MessageDto> shown = new ArrayList<>();
        for (Message message : messages) {
            shown.add(MessageDto.from(message));
        }
        markOthersMessagesRead(messages, user);
        return shown;
    }

    @PostMapping("/reservations/{reservationId}/messages")
    @ResponseStatus(HttpStatus.CREATED)
    public MessageDto send(@RequestHeader(value = "Authorization", required = false) String token,
                           @PathVariable int reservationId, @RequestBody MessageText request) {
        User user = tokenStore.currentUser(token);
        Reservation reservation = reservationRules.findVisible(user, reservationId);
        requireText(request.text());

        Message message = new Message();
        message.setReservation(reservation);
        message.setSender(user);
        message.setText(request.text());
        return MessageDto.from(messageRepository.save(message));
    }

    @PutMapping("/messages/{id}")
    public MessageDto edit(@RequestHeader(value = "Authorization", required = false) String token,
                           @PathVariable int id, @RequestBody MessageText request) {
        User user = tokenStore.currentUser(token);
        requireText(request.text());
        Message message = messageRepository.findById(id).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Message not found"));
        if (message.getSender().getId() != user.getId()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the sender can edit a message");
        }
        message.setText(request.text());
        message.setEdited(true);
        return MessageDto.from(messageRepository.save(message));
    }

    private void markOthersMessagesRead(List<Message> messages, User reader) {
        LocalDateTime now = LocalDateTime.now();
        for (Message message : messages) {
            if (message.getSender().getId() != reader.getId() && message.getReadAt() == null) {
                message.setReadAt(now);
            }
        }
        messageRepository.saveAll(messages);
    }

    private void requireText(String text) {
        if (text == null || text.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Message text is required");
        }
    }
}
