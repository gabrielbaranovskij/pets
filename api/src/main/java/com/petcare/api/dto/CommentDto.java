package com.petcare.api.dto;

import com.petcare.api.model.Comment;
import com.petcare.api.utils.Format;

import java.util.ArrayList;
import java.util.List;

public record CommentDto(int id, int authorId, String authorName, String text, String dateCreated, boolean edited,
                         List<CommentDto> replies) {

    public static CommentDto from(Comment comment) {
        List<CommentDto> replies = new ArrayList<>();
        for (Comment reply : comment.getReplies()) {
            replies.add(from(reply));
        }
        return new CommentDto(comment.getId(), comment.getAuthor().getId(), Format.fullName(comment.getAuthor()),
                comment.getText(), Format.dateTime(comment.getDateCreated()), comment.getDateEdited() != null,
                replies);
    }
}
