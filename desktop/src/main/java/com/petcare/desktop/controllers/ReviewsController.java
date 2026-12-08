package com.petcare.desktop.controllers;

import com.petcare.desktop.hibernate.CustomHibernate;
import com.petcare.desktop.model.*;
import com.petcare.desktop.utils.Alerts;
import com.petcare.desktop.utils.Input;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;

/**
 * Reviews and comments tab (requirements 12, 13).
 * Administrator: activates / deactivates and deletes reviews, deletes inappropriate comments.
 * Everyone: writes comments, replies to comments and edits their own comments.
 * Ratings are averages of ACTIVE reviews only (Company.getRating(), Caretaker.getRating()).
 */
public class ReviewsController {

    @FXML
    private ComboBox<Company> companyCombo;
    @FXML
    private Button allCompaniesButton;
    @FXML
    private Label companyRatingLabel;
    @FXML
    private Label caretakerRatingsLabel;
    @FXML
    private TableView<Review> reviewsTable;
    @FXML
    private TableColumn<Review, String> idColumn;
    @FXML
    private TableColumn<Review, String> dateColumn;
    @FXML
    private TableColumn<Review, String> authorColumn;
    @FXML
    private TableColumn<Review, String> targetColumn;
    @FXML
    private TableColumn<Review, String> ratingColumn;
    @FXML
    private TableColumn<Review, String> petRatingColumn;
    @FXML
    private TableColumn<Review, String> commentColumn;
    @FXML
    private TableColumn<Review, String> activeColumn;
    @FXML
    private HBox moderationBox;
    @FXML
    private TreeView<Comment> commentsTree;
    @FXML
    private TextArea commentArea;
    @FXML
    private Button deleteCommentButton;

    private User currentUser;
    private CustomHibernate db;
    private Company ownCompany;

    public void init(User currentUser, CustomHibernate db) {
        this.currentUser = currentUser;
        this.db = db;
        boolean admin = currentUser instanceof Administrator;
        moderationBox.setVisible(admin);
        deleteCommentButton.setVisible(admin);
        if (currentUser instanceof CompanyManager manager) {
            ownCompany = manager.getCompany();
            companyCombo.setDisable(true);
            allCompaniesButton.setVisible(false);
        }
    }

    @FXML
    private void initialize() {
        idColumn.setCellValueFactory(row -> new SimpleStringProperty(String.valueOf(row.getValue().getId())));
        dateColumn.setCellValueFactory(row -> new SimpleStringProperty(
                row.getValue().getDateCreated() == null ? "" : row.getValue().getDateCreated().withNano(0).toString()));
        authorColumn.setCellValueFactory(row -> new SimpleStringProperty(fullName(row.getValue().getAuthor())));
        targetColumn.setCellValueFactory(row -> new SimpleStringProperty(reviewTarget(row.getValue())));
        ratingColumn.setCellValueFactory(row -> new SimpleStringProperty(String.valueOf(row.getValue().getRating())));
        petRatingColumn.setCellValueFactory(row -> new SimpleStringProperty(
                row.getValue().getPetBehaviorRating() == null ? "" : row.getValue().getPetBehaviorRating().toString()));
        commentColumn.setCellValueFactory(row -> new SimpleStringProperty(row.getValue().getComment()));
        activeColumn.setCellValueFactory(row -> new SimpleStringProperty(row.getValue().isActive() ? "yes" : "no"));

        commentsTree.setCellFactory(tree -> new CommentCell());
        commentsTree.setRoot(new TreeItem<>());
        commentsTree.getSelectionModel().selectedItemProperty().addListener((obs, old, item) -> {
            if (item != null && isMine(item.getValue())) {
                commentArea.setText(item.getValue().getText());
            }
        });
        companyCombo.valueProperty().addListener((obs, old, company) -> showCompany(company));
    }

    public void refresh() {
        if (ownCompany == null) {
            companyCombo.getItems().setAll(db.findAll(Company.class));
            showCompany(companyCombo.getValue());
        } else {
            companyCombo.getItems().setAll(db.findById(Company.class, ownCompany.getId()));
            companyCombo.setValue(companyCombo.getItems().get(0));
            showCompany(companyCombo.getValue());
        }
    }

    @FXML
    private void showAllCompanies() {
        companyCombo.setValue(null);
    }

    /** Shows ratings, reviews and comments of one company, or of all companies when company is null. */
    private void showCompany(Company company) {
        showRatings(company);
        reviewsTable.setItems(FXCollections.observableArrayList(db.getReviews(company)));
        showComments(company);
    }

    private void showRatings(Company company) {
        if (company == null) {
            companyRatingLabel.setText("Choose a company to see its rating.");
            caretakerRatingsLabel.setText("");
            return;
        }
        Company fresh = db.findById(Company.class, company.getId());
        companyRatingLabel.setText(fresh.getName() + " rating: " + String.format("%.2f", fresh.getRating())
                + " (average of active reviews)");
        String caretakers = "Caretakers: ";
        for (Caretaker caretaker : db.getCaretakers(company)) {
            caretakers += fullName(caretaker) + " " + String.format("%.2f", caretaker.getRating()) + ";  ";
        }
        caretakerRatingsLabel.setText(caretakers);
    }

    private String fullName(User user) {
        if (user == null) {
            return "";
        }
        return user.getName() + (user.getSurname() == null ? "" : " " + user.getSurname());
    }

    private String reviewTarget(Review review) {
        if (review.getReviewedCompany() != null) {
            return "Company " + review.getReviewedCompany().getName();
        }
        return "User " + fullName(review.getReviewedUser());
    }

    // ---------- reviews (administrator) ----------

    @FXML
    private void toggleReviewActive() {
        Review selected = reviewsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            Alerts.error("Select a review first.");
            return;
        }
        try {
            Review fresh = db.findById(Review.class, selected.getId());
            fresh.setActive(!fresh.isActive());
            db.update(fresh);
            showCompany(companyCombo.getValue());
        } catch (RuntimeException e) {
            Alerts.error(e.getMessage());
        }
    }

    @FXML
    private void deleteReview() {
        Review selected = reviewsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            Alerts.error("Select a review first.");
            return;
        }
        if (!Alerts.confirm("Delete review " + selected.getId() + "?")) {
            return;
        }
        try {
            db.delete(Review.class, selected.getId());
            showCompany(companyCombo.getValue());
        } catch (RuntimeException e) {
            Alerts.error(e.getMessage());
        }
    }

    // ---------- comments ----------

    private void showComments(Company company) {
        TreeItem<Comment> root = commentsTree.getRoot();
        root.getChildren().clear();
        for (Comment comment : db.getTopLevelComments(company)) {
            root.getChildren().add(buildTreeItem(comment));
        }
        commentArea.clear();
    }

    /** Recursive: a comment's tree item contains the items of all its replies, at any depth. */
    private TreeItem<Comment> buildTreeItem(Comment comment) {
        TreeItem<Comment> item = new TreeItem<>(comment);
        item.setExpanded(true);
        for (Comment reply : comment.getReplies()) {
            item.getChildren().add(buildTreeItem(reply));
        }
        return item;
    }

    private Comment selectedComment() {
        TreeItem<Comment> item = commentsTree.getSelectionModel().getSelectedItem();
        return item == null ? null : item.getValue();
    }

    private boolean isMine(Comment comment) {
        return comment != null && comment.getAuthor().getId() == currentUser.getId();
    }

    @FXML
    private void addComment() {
        if (companyCombo.getValue() == null) {
            Alerts.error("Choose a company first.");
            return;
        }
        try {
            Comment comment = new Comment();
            comment.setText(Input.required(commentArea.getText(), "Comment"));
            comment.setAuthor(currentUser);
            comment.setCompany(companyCombo.getValue());
            db.create(comment);
            showComments(companyCombo.getValue());
        } catch (RuntimeException e) {
            Alerts.error(e.getMessage());
        }
    }

    @FXML
    private void replyToComment() {
        Comment parent = selectedComment();
        if (parent == null) {
            Alerts.error("Select the comment you want to answer.");
            return;
        }
        try {
            Comment reply = new Comment();
            reply.setText(Input.required(commentArea.getText(), "Reply"));
            reply.setAuthor(currentUser);
            reply.setParent(parent);
            reply.setCompany(parent.getCompany());
            reply.setCaretaker(parent.getCaretaker());
            db.create(reply);
            showComments(companyCombo.getValue());
        } catch (RuntimeException e) {
            Alerts.error(e.getMessage());
        }
    }

    @FXML
    private void editComment() {
        Comment selected = selectedComment();
        if (!isMine(selected)) {
            Alerts.error("Select one of your own comments first.");
            return;
        }
        try {
            Comment fresh = db.findById(Comment.class, selected.getId());
            fresh.setText(Input.required(commentArea.getText(), "Comment"));
            db.update(fresh);
            showComments(companyCombo.getValue());
        } catch (RuntimeException e) {
            Alerts.error(e.getMessage());
        }
    }

    @FXML
    private void deleteComment() {
        Comment selected = selectedComment();
        if (selected == null) {
            Alerts.error("Select a comment first.");
            return;
        }
        if (!Alerts.confirm("Delete this comment and all its replies?")) {
            return;
        }
        try {
            db.delete(Comment.class, selected.getId());
            showComments(companyCombo.getValue());
        } catch (RuntimeException e) {
            Alerts.error(e.getMessage());
        }
    }

    /** How one comment looks in the tree. */
    private class CommentCell extends TreeCell<Comment> {
        @Override
        protected void updateItem(Comment comment, boolean empty) {
            super.updateItem(comment, empty);
            if (empty || comment == null) {
                setText(null);
                return;
            }
            String text = fullName(comment.getAuthor()) + "  (" + comment.getDateCreated().withNano(0) + "):  "
                    + comment.getText();
            if (comment.getDateEdited() != null) {
                text += "  (edited)";
            }
            setText(text);
        }
    }
}
