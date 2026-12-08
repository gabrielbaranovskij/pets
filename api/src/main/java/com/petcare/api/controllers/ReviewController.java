package com.petcare.api.controllers;

import com.petcare.api.dto.ReviewDto;
import com.petcare.api.logic.ReservationRules;
import com.petcare.api.logic.TokenStore;
import com.petcare.api.model.Reservation;
import com.petcare.api.model.ReservationStatus;
import com.petcare.api.model.Review;
import com.petcare.api.model.User;
import com.petcare.api.repositories.ReviewRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;

@RestController
public class ReviewController {

    public record NewReview(String target, Integer rating, String comment, Integer petBehaviorRating) {
    }

    private final ReviewRepository reviewRepository;
    private final ReservationRules reservationRules;
    private final TokenStore tokenStore;

    public ReviewController(ReviewRepository reviewRepository, ReservationRules reservationRules,
                            TokenStore tokenStore) {
        this.reviewRepository = reviewRepository;
        this.reservationRules = reservationRules;
        this.tokenStore = tokenStore;
    }

    @GetMapping("/reservations/{reservationId}/reviews")
    public List<ReviewDto> list(@RequestHeader(value = "Authorization", required = false) String token,
                                @PathVariable int reservationId) {
        User user = tokenStore.currentUser(token);
        reservationRules.findVisible(user, reservationId);
        List<ReviewDto> reviews = new ArrayList<>();
        for (Review review : reviewRepository.findByReservationIdOrderById(reservationId)) {
            if (review.isActive()) {
                reviews.add(ReviewDto.from(review));
            }
        }
        return reviews;
    }

    @PostMapping("/reservations/{reservationId}/reviews")
    @ResponseStatus(HttpStatus.CREATED)
    public ReviewDto create(@RequestHeader(value = "Authorization", required = false) String token,
                            @PathVariable int reservationId, @RequestBody NewReview request) {
        User user = tokenStore.currentUser(token);
        Reservation reservation = reservationRules.findVisible(user, reservationId);
        String role = TokenStore.roleOf(user);
        if (!role.equals(TokenStore.PET_OWNER) && !role.equals(TokenStore.CARETAKER)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the owner or the caretaker can write a review");
        }
        if (reservation.getStatus() != ReservationStatus.COMPLETED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You can review only a completed reservation");
        }
        if (reviewRepository.existsByReservationIdAndAuthorId(reservationId, user.getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You have already reviewed this reservation");
        }
        requireRating(request.rating(), "rating");

        Review review = new Review();
        review.setReservation(reservation);
        review.setAuthor(user);
        review.setRating(request.rating());
        review.setComment(request.comment());
        chooseReviewedSide(review, reservation, role, request);
        return ReviewDto.from(reviewRepository.save(review));
    }

    private void chooseReviewedSide(Review review, Reservation reservation, String role, NewReview request) {
        String target = request.target();
        if (role.equals(TokenStore.PET_OWNER) && "COMPANY".equals(target)) {
            review.setReviewedCompany(reservation.getService().getCompany());
        } else if (role.equals(TokenStore.PET_OWNER) && "CARETAKER".equals(target)) {
            review.setReviewedUser(reservation.getCaretaker());
        } else if (role.equals(TokenStore.CARETAKER) && "OWNER".equals(target)) {
            requireRating(request.petBehaviorRating(), "petBehaviorRating");
            review.setPetBehaviorRating(request.petBehaviorRating());
            review.setReviewedUser(reservation.getPetOwner());
        } else {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "target must be COMPANY or CARETAKER for owners, OWNER for caretakers");
        }
    }

    private void requireRating(Integer value, String fieldName) {
        if (value == null || value < 1 || value > 5) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, fieldName + " must be from 1 to 5");
        }
    }
}
