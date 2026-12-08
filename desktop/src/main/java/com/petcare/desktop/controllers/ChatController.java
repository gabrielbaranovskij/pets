package com.petcare.desktop.controllers;

import com.petcare.desktop.hibernate.CustomHibernate;
import com.petcare.desktop.model.Message;
import com.petcare.desktop.model.Reservation;
import com.petcare.desktop.model.User;
import com.petcare.desktop.utils.Alerts;
import com.petcare.desktop.utils.Input;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextArea;

import java.time.LocalDateTime;

/**
 * Chat of one reservation (requirement 10). The logged-in administrator / manager is the sender.
 * Unread messages from other people are shown in bold; opening the chat marks them as read.
 */
public class ChatController {

    @FXML
    private Label chatTitle;
    @FXML
    private ListView<Message> messagesList;
    @FXML
    private TextArea messageArea;
    @FXML
    private Button sendButton;
    @FXML
    private Button editButton;

    private User currentUser;
    private CustomHibernate db;
    private Reservation reservation;

    public void init(User currentUser, CustomHibernate db) {
        this.currentUser = currentUser;
        this.db = db;
    }

    @FXML
    private void initialize() {
        messagesList.setCellFactory(list -> new MessageCell());
        messagesList.getSelectionModel().selectedItemProperty().addListener((obs, old, message) -> {
            if (message != null && isMine(message)) {
                messageArea.setText(message.getText());
            }
        });
        showReservation(null);
    }

    /** Shows the messages, then marks the ones from other people as read in the database. */
    public void showReservation(Reservation chosen) {
        reservation = chosen;
        messageArea.clear();
        sendButton.setDisable(chosen == null);
        editButton.setDisable(chosen == null);
        if (chosen == null) {
            chatTitle.setText("Chat (select a reservation)");
            messagesList.getItems().clear();
            return;
        }
        chatTitle.setText("Chat of reservation " + chosen.getId());
        messagesList.getItems().setAll(db.getMessages(chosen));
        db.markMessagesRead(chosen, currentUser);
    }

    private boolean isMine(Message message) {
        return message.getSender().getId() == currentUser.getId();
    }

    @FXML
    private void sendMessage() {
        try {
            Message message = new Message();
            message.setText(Input.required(messageArea.getText(), "Message"));
            message.setSender(currentUser);
            message.setReservation(reservation);
            message.setSentAt(LocalDateTime.now());
            db.create(message);
            showReservation(reservation);
        } catch (RuntimeException e) {
            Alerts.error(e.getMessage());
        }
    }

    /** Only the sender may edit a message; it is then marked as edited. */
    @FXML
    private void editMessage() {
        Message selected = messagesList.getSelectionModel().getSelectedItem();
        if (selected == null || !isMine(selected)) {
            Alerts.error("Select one of your own messages first.");
            return;
        }
        try {
            Message fresh = db.findById(Message.class, selected.getId());
            fresh.setText(Input.required(messageArea.getText(), "Message"));
            fresh.setEdited(true);
            db.update(fresh);
            showReservation(reservation);
        } catch (RuntimeException e) {
            Alerts.error(e.getMessage());
        }
    }

    /** How one message looks in the list. */
    private class MessageCell extends ListCell<Message> {
        @Override
        protected void updateItem(Message message, boolean empty) {
            super.updateItem(message, empty);
            getStyleClass().remove("unread-message");
            if (empty || message == null) {
                setText(null);
                return;
            }
            String text = message.getSentAt().withNano(0) + "  " + message.getSender().getName() + " "
                    + message.getSender().getSurname() + ":\n" + message.getText();
            if (message.isEdited()) {
                text += "  (edited)";
            }
            boolean unread = message.getReadAt() == null && !isMine(message);
            if (unread) {
                text = "NEW  " + text;
                getStyleClass().add("unread-message");
            }
            setText(text);
            setWrapText(true);
            setPrefWidth(0);
        }
    }
}
