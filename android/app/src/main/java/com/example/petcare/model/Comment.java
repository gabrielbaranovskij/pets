package com.example.petcare.model;

import lombok.Getter;
import lombok.Setter;
import java.util.List;

@Getter
@Setter

public class Comment {
    private int id;
    private int authorId;
    private String authorName;
    private String text;
    private String dateCreated;
    private boolean edited;
    private List<Comment> replies;
    private transient int depth;
}
