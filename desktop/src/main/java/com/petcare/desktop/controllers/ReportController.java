package com.petcare.desktop.controllers;

import com.petcare.desktop.hibernate.CustomHibernate;
import com.petcare.desktop.model.*;
import com.petcare.desktop.utils.Alerts;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.VBox;

import java.io.File;
import java.time.LocalDateTime;

/**
 * Read-only view of the service report of one reservation (requirement 11; the caretaker fills it in the
 * Android app). Only the incident status can be changed here.
 */
public class ReportController {

    @FXML
    private VBox reportBox;
    @FXML
    private Label reportTitle;
    @FXML
    private Label actualStartLabel;
    @FXML
    private Label actualEndLabel;
    @FXML
    private Label fedLabel;
    @FXML
    private Label distanceLabel;
    @FXML
    private Label descriptionLabel;
    @FXML
    private TableView<ReportPhoto> photosTable;
    @FXML
    private TableColumn<ReportPhoto, String> photoDateColumn;
    @FXML
    private TableColumn<ReportPhoto, String> photoPathColumn;
    @FXML
    private Label photoStatus;
    @FXML
    private ImageView photoView;
    @FXML
    private TableView<Incident> incidentsTable;
    @FXML
    private TableColumn<Incident, String> incidentDateColumn;
    @FXML
    private TableColumn<Incident, String> incidentTextColumn;
    @FXML
    private TableColumn<Incident, String> incidentStatusColumn;
    @FXML
    private ComboBox<IncidentStatus> incidentStatusCombo;

    private CustomHibernate db;
    private Reservation reservation;

    public void init(CustomHibernate db) {
        this.db = db;
    }

    @FXML
    private void initialize() {
        photoDateColumn.setCellValueFactory(row -> new SimpleStringProperty(timeText(row.getValue().getUploadedAt())));
        photoPathColumn.setCellValueFactory(row -> new SimpleStringProperty(row.getValue().getFilePath()));
        incidentDateColumn.setCellValueFactory(row -> new SimpleStringProperty(timeText(row.getValue().getRegDate())));
        incidentTextColumn.setCellValueFactory(row -> new SimpleStringProperty(row.getValue().getDescription()));
        incidentStatusColumn.setCellValueFactory(row -> new SimpleStringProperty(row.getValue().getStatus().toString()));
        incidentStatusCombo.getItems().setAll(IncidentStatus.values());
        photosTable.getSelectionModel().selectedItemProperty().addListener((obs, old, photo) -> showPhoto(photo));
        showReservation(null);
    }

    private String timeText(LocalDateTime time) {
        return time == null ? "-" : time.withNano(0).toString();
    }

    public void showReservation(Reservation chosen) {
        reservation = chosen;
        ServiceReport report = chosen == null ? null : chosen.getReport();
        reportBox.setDisable(report == null);
        showPhoto(null);
        if (report == null) {
            reportTitle.setText(chosen == null ? "Service report (select a reservation)" : "No report yet");
            for (Label label : new Label[]{actualStartLabel, actualEndLabel, fedLabel, distanceLabel, descriptionLabel}) {
                label.setText("");
            }
            photosTable.getItems().clear();
            incidentsTable.getItems().clear();
            return;
        }
        reportTitle.setText("Service report of reservation " + chosen.getId());
        actualStartLabel.setText(timeText(report.getActualStart()));
        actualEndLabel.setText(timeText(report.getActualEnd()));
        fedLabel.setText(report.isWasFed() ? "yes" : "no");
        distanceLabel.setText(report.getDistanceWalkedKm() + " km");
        descriptionLabel.setText(report.getActionsDescription());
        photosTable.setItems(FXCollections.observableArrayList(report.getPhotos()));
        incidentsTable.setItems(FXCollections.observableArrayList(report.getIncidents()));
    }

    /** Photos are files saved by the API; they can only be shown if the file is reachable from this computer. */
    private void showPhoto(ReportPhoto photo) {
        photoView.setImage(null);
        if (photo == null) {
            photoStatus.setText("Select a photo to see it.");
            return;
        }
        File file = new File(photo.getFilePath());
        if (file.exists()) {
            photoView.setImage(new Image(file.toURI().toString()));
            photoStatus.setText(file.getAbsolutePath());
        } else {
            photoStatus.setText("File not found on this computer: " + file.getAbsolutePath());
        }
    }

    @FXML
    private void changeIncidentStatus() {
        Incident selected = incidentsTable.getSelectionModel().getSelectedItem();
        if (selected == null || incidentStatusCombo.getValue() == null) {
            Alerts.error("Select an incident and the new status.");
            return;
        }
        try {
            Incident fresh = db.findById(Incident.class, selected.getId());
            fresh.setStatus(incidentStatusCombo.getValue());
            db.update(fresh);
            showReservation(db.findById(Reservation.class, reservation.getId()));
        } catch (RuntimeException e) {
            Alerts.error(e.getMessage());
        }
    }
}
