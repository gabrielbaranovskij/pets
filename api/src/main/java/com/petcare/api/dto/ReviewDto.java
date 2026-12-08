package com.petcare.api.dto;

import com.petcare.api.model.Review;
import com.petcare.api.utils.Format;

public record ReviewDto(int id, int authorId, String authorName, String target, int rating,
                        Integer petBehaviorRating, String comment, String dateCreated) {

    public static ReviewDto from(Review review) {
        return new ReviewDto(review.getId(), review.getAuthor().getId(), Format.fullName(review.getAuthor()),
                targetOf(review), review.getRating(), review.getPetBehaviorRating(), review.getComment(),
                Format.dateTime(review.getDateCreated()));
    }

    private static String targetOf(Review review) {
        if (review.getReviewedCompany() != null) {
            return "COMPANY";
        }
        int ownerId = review.getReservation().getPetOwner().getId();
        return review.getReviewedUser().getId() == ownerId ? "OWNER" : "CARETAKER";
    }
}
