package com.petcare.desktop.controllers;

import com.petcare.desktop.hibernate.CustomHibernate;
import com.petcare.desktop.logic.ReservationRules;
import com.petcare.desktop.model.*;
import com.petcare.desktop.utils.Alerts;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;

/**
 * Reservations tab (requirements 9-11): filtered list, status changes with history.
 * The chat and the service report of the selected reservation have their own controllers.
 * A company manager only sees reservations of their company's services.
 */
public class ReservationsController {

    @FXML
    private ComboBox<ReservationStatus> statusFilter;
    @FXML
    private ComboBox<PetService> serviceFilter;
    @FXML
    private Button deleteButton;
    @FXML
    private TableView<Reservation> reservationsTable;
    @FXML
    private TableColumn<Reservation, String> idColumn;
    @FXML
    private TableColumn<Reservation, String> startColumn;
    @FXML
    private TableColumn<Reservation, String> ownerColumn;
    @FXML
    private TableColumn<Reservation, String> petColumn;
    @FXML
    private TableColumn<Reservation, String> serviceColumn;
    @FXML
    private TableColumn<Reservation, String> caretakerColumn;
    @FXML
    private TableColumn<Reservation, String> statusColumn;
    @FXML
    private TableColumn<Reservation, String> priceColumn;
    @FXML
    private TableColumn<Reservation, String> unreadColumn;
    @FXML
    private ComboBox<ReservationStatus> nextStatusCombo;
    @FXML
    private ListView<String> statusHistoryList;
    @FXML
    private ChatController chatController;
    @FXML
    private ReportController reportController;

    private User currentUser;
    private CustomHibernate db;
    private Company ownCompany;

    public void init(User currentUser, CustomHibernate db) {
        this.currentUser = currentUser;
        this.db = db;
        if (currentUser instanceof CompanyManager manager) {
            ownCompany = manager.getCompany();
        }
        deleteButton.setVisible(currentUser instanceof Administrator);
        chatController.init(currentUser, db);
        reportController.init(db);
    }

    @FXML
    private void initialize() {
        idColumn.setCellValueFactory(row -> new SimpleStringProperty(String.valueOf(row.getValue().getId())));
        startColumn.setCellValueFactory(row -> new SimpleStringProperty(row.getValue().getStartTime().toString()));
        ownerColumn.setCellValueFactory(row -> new SimpleStringProperty(row.getValue().getPetOwner().getName()
                + " " + row.getValue().getPetOwner().getSurname()));
        petColumn.setCellValueFactory(row -> new SimpleStringProperty(row.getValue().getPet().getName()));
        serviceColumn.setCellValueFactory(row -> new SimpleStringProperty(row.getValue().getService().getTitle()));
        caretakerColumn.setCellValueFactory(row -> new SimpleStringProperty(
                row.getValue().getCaretaker() == null ? "" : row.getValue().getCaretaker().getName()));
        statusColumn.setCellValueFactory(row -> new SimpleStringProperty(row.getValue().getStatus().toString()));
        priceColumn.setCellValueFactory(row -> new SimpleStringProperty(String.valueOf(row.getValue().getPrice())));
        unreadColumn.setCellValueFactory(row -> new SimpleStringProperty(unreadCount(row.getValue())));

        statusFilter.getItems().setAll(ReservationStatus.values());
        reservationsTable.getSelectionModel().selectedItemProperty()
                .addListener((obs, old, reservation) -> showReservation(reservation));
    }

    public void refresh() {
        serviceFilter.getItems().setAll(db.getServices(ownCompany));
        applyFilter();
    }

    /** Messages from other people that nobody has opened yet. */
    private String unreadCount(Reservation reservation) {
        int count = 0;
        for (Message message : reservation.getMessages()) {
            if (message.getReadAt() == null && message.getSender().getId() != currentUser.getId()) {
                count++;
            }
        }
        return count == 0 ? "" : String.valueOf(count);
    }

    /** Filtered read from the database (JPQL with the chosen status and service). */
    @FXML
    private void applyFilter() {
        reservationsTable.setItems(FXCollections.observableArrayList(
                db.getReservations(ownCompany, statusFilter.getValue(), serviceFilter.getValue())));
    }

    @FXML
    private void clearFilter() {
        statusFilter.setValue(null);
        serviceFilter.setValue(null);
        applyFilter();
    }

    private void showReservation(Reservation reservation) {
        chatController.showReservation(reservation);
        reportController.showReservation(reservation);
        statusHistoryList.getItems().clear();
        nextStatusCombo.getItems().clear();
        if (reservation == null) {
            return;
        }
        nextStatusCombo.getItems().setAll(ReservationRules.nextStatuses(reservation.getStatus(), currentUser));
        for (StatusChange change : reservation.getStatusChanges()) {
            statusHistoryList.getItems().add(change.getChangedAt().withNano(0) + "   "
                    + change.getOldStatus() + " -> " + change.getNewStatus());
        }
    }

    @FXML
    private void changeStatus() {
        Reservation selected = reservationsTable.getSelectionModel().getSelectedItem();
        ReservationStatus newStatus = nextStatusCombo.getValue();
        if (selected == null || newStatus == null) {
            Alerts.error("Select a reservation and the new status.");
            return;
        }
        if (!ReservationRules.canChange(selected.getStatus(), newStatus, currentUser)) {
            Alerts.error("You cannot change " + selected.getStatus() + " to " + newStatus + ".");
            return;
        }
        try {
            db.changeReservationStatus(selected.getId(), newStatus);
            applyFilter();
            selectReservation(selected.getId());
        } catch (RuntimeException e) {
            Alerts.error(e.getMessage());
        }
    }

    private void selectReservation(int id) {
        for (Reservation reservation : reservationsTable.getItems()) {
            if (reservation.getId() == id) {
                reservationsTable.getSelectionModel().select(reservation);
            }
        }
    }

    @FXML
    private void deleteReservation() {
        Reservation selected = reservationsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            Alerts.error("Select a reservation first.");
            return;
        }
        if (!Alerts.confirm("Delete reservation " + selected.getId() + " with its messages and report?")) {
            return;
        }
        try {
            db.delete(Reservation.class, selected.getId());
            applyFilter();
        } catch (RuntimeException e) {
            Alerts.error(e.getMessage() + "\n\nA reservation with reviews cannot be deleted.");
        }
    }
}
