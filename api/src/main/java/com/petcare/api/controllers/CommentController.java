package com.petcare.api.controllers;

import com.petcare.api.dto.CommentDto;
import com.petcare.api.logic.TokenStore;
import com.petcare.api.model.Comment;
import com.petcare.api.model.Company;
import com.petcare.api.model.User;
import com.petcare.api.repositories.CommentRepository;
import com.petcare.api.repositories.CompanyRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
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
public class CommentController {

    public record NewComment(String text, Integer parentId) {
    }

    public record EditedComment(String text) {
    }

    private final CommentRepository commentRepository;
    private final CompanyRepository companyRepository;
    private final TokenStore tokenStore;

    public CommentController(CommentRepository commentRepository, CompanyRepository companyRepository,
                             TokenStore tokenStore) {
        this.commentRepository = commentRepository;
        this.companyRepository = companyRepository;
        this.tokenStore = tokenStore;
    }

    @GetMapping("/companies/{companyId}/comments")
    public List<CommentDto> tree(@RequestHeader(value = "Authorization", required = false) String token,
                                 @PathVariable int companyId) {
        tokenStore.currentUser(token);
        List<CommentDto> topLevel = new ArrayList<>();
        for (Comment comment : commentRepository.findByCompanyIdAndParentIsNullOrderById(companyId)) {
            topLevel.add(CommentDto.from(comment));
        }
        return topLevel;
    }

    @PostMapping("/companies/{companyId}/comments")
    @ResponseStatus(HttpStatus.CREATED)
    public CommentDto create(@RequestHeader(value = "Authorization", required = false) String token,
                             @PathVariable int companyId, @RequestBody NewComment request) {
        User user = tokenStore.currentUser(token);
        requireText(request.text());
        Company company = companyRepository.findById(companyId).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Company not found"));

        Comment comment = new Comment();
        comment.setText(request.text());
        comment.setAuthor(user);
        comment.setCompany(company);
        comment.setParent(findParent(request.parentId(), companyId));
        return CommentDto.from(commentRepository.save(comment));
    }

    @PutMapping("/comments/{id}")
    public CommentDto edit(@RequestHeader(value = "Authorization", required = false) String token,
                           @PathVariable int id, @RequestBody EditedComment request) {
        User user = tokenStore.currentUser(token);
        requireText(request.text());
        Comment comment = findComment(id);
        if (comment.getAuthor().getId() != user.getId()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the author can edit a comment");
        }
        comment.setText(request.text());
        comment.setDateEdited(LocalDateTime.now());
        return CommentDto.from(commentRepository.save(comment));
    }

    @DeleteMapping("/comments/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@RequestHeader(value = "Authorization", required = false) String token, @PathVariable int id) {
        User user = tokenStore.currentUser(token);
        if (!TokenStore.ADMINISTRATOR.equals(TokenStore.roleOf(user))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only an administrator can delete comments");
        }
        commentRepository.delete(findComment(id));
    }

    private Comment findParent(Integer parentId, int companyId) {
        if (parentId == null) {
            return null;
        }
        Comment parent = findComment(parentId);
        if (parent.getCompany() == null || parent.getCompany().getId() != companyId) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The comment you answer belongs to another company");
        }
        return parent;
    }

    private Comment findComment(int id) {
        return commentRepository.findById(id).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Comment not found"));
    }

    private void requireText(String text) {
        if (text == null || text.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Comment text is required");
        }
    }
}
