package com.example.petcare.model;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class Review {
    private int id;
    private int authorId;
    private String authorName;
    private String target;
    private int rating;
    private Integer petBehaviorRating;
    private String comment;
    private String dateCreated;
}
