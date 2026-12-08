package com.petcare.desktop.controllers;

import com.petcare.desktop.hibernate.CustomHibernate;
import com.petcare.desktop.logic.FreeSlotCalculator;
import com.petcare.desktop.logic.FreeSlotCalculator.FreeSlot;
import com.petcare.desktop.model.*;
import com.petcare.desktop.utils.Alerts;
import com.petcare.desktop.utils.Input;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

/**
 * Calendar tab (requirement 8): work days, breaks, vacations / unavailable days and the maximum
 * number of pets of one caretaker, plus the free slots of a service on a chosen day.
 */
public class CalendarController {

    @FXML
    private ComboBox<Caretaker> caretakerCombo;
    @FXML
    private TextField maxPetsField;
    @FXML
    private HBox scheduleBox;
    @FXML
    private TableView<WorkDay> workDaysTable;
    @FXML
    private TableColumn<WorkDay, String> dayColumn;
    @FXML
    private TableColumn<WorkDay, String> dayStartColumn;
    @FXML
    private TableColumn<WorkDay, String> dayEndColumn;
    @FXML
    private ComboBox<DayOfWeek> dayCombo;
    @FXML
    private TextField dayStartField;
    @FXML
    private TextField dayEndField;
    @FXML
    private Label breaksLabel;
    @FXML
    private TableView<WorkBreak> breaksTable;
    @FXML
    private TableColumn<WorkBreak, String> breakStartColumn;
    @FXML
    private TableColumn<WorkBreak, String> breakEndColumn;
    @FXML
    private TextField breakStartField;
    @FXML
    private TextField breakEndField;
    @FXML
    private TableView<TimeOff> timeOffTable;
    @FXML
    private TableColumn<TimeOff, String> offStartColumn;
    @FXML
    private TableColumn<TimeOff, String> offEndColumn;
    @FXML
    private TableColumn<TimeOff, String> offTypeColumn;
    @FXML
    private TableColumn<TimeOff, String> offReasonColumn;
    @FXML
    private DatePicker offStartPicker;
    @FXML
    private DatePicker offEndPicker;
    @FXML
    private ComboBox<TimeOffType> offTypeCombo;
    @FXML
    private TextField offReasonField;
    @FXML
    private ComboBox<PetService> slotServiceCombo;
    @FXML
    private DatePicker slotDatePicker;
    @FXML
    private ListView<FreeSlot> freeSlotsList;

    private CustomHibernate db;
    private Company ownCompany;
    /** Newest copy of the chosen caretaker, reloaded after every change. */
    private Caretaker caretaker;

    public void init(User currentUser, CustomHibernate db) {
        this.db = db;
        if (currentUser instanceof CompanyManager manager) {
            ownCompany = manager.getCompany();
        }
    }

    @FXML
    private void initialize() {
        dayColumn.setCellValueFactory(row -> new SimpleStringProperty(row.getValue().getDayOfWeek().toString()));
        dayStartColumn.setCellValueFactory(row -> new SimpleStringProperty(row.getValue().getStartTime().toString()));
        dayEndColumn.setCellValueFactory(row -> new SimpleStringProperty(row.getValue().getEndTime().toString()));
        breakStartColumn.setCellValueFactory(row -> new SimpleStringProperty(row.getValue().getStartTime().toString()));
        breakEndColumn.setCellValueFactory(row -> new SimpleStringProperty(row.getValue().getEndTime().toString()));
        offStartColumn.setCellValueFactory(row -> new SimpleStringProperty(row.getValue().getStartDate().toString()));
        offEndColumn.setCellValueFactory(row -> new SimpleStringProperty(row.getValue().getEndDate().toString()));
        offTypeColumn.setCellValueFactory(row -> new SimpleStringProperty(String.valueOf(row.getValue().getType())));
        offReasonColumn.setCellValueFactory(row -> new SimpleStringProperty(row.getValue().getReason()));

        dayCombo.getItems().setAll(DayOfWeek.values());
        offTypeCombo.getItems().setAll(TimeOffType.values());
        slotDatePicker.setValue(LocalDate.now().plusDays(1));
        freeSlotsList.setPlaceholder(new Label("Choose a service and a date, then press \"Show free slots\"."));

        caretakerCombo.valueProperty().addListener((obs, old, chosen) -> showCaretaker(chosen));
        workDaysTable.getSelectionModel().selectedItemProperty().addListener((obs, old, day) -> showWorkDay(day));
        showCaretaker(null);
    }

    public void refresh() {
        caretakerCombo.getItems().setAll(db.getCaretakers(ownCompany));
        slotServiceCombo.getItems().setAll(db.getServices(ownCompany));
        showCaretaker(null);
    }

    // ---------- caretaker ----------

    private void showCaretaker(Caretaker chosen) {
        scheduleBox.setDisable(chosen == null);
        if (chosen == null) {
            caretaker = null;
            maxPetsField.clear();
            workDaysTable.getItems().clear();
            timeOffTable.getItems().clear();
            showWorkDay(null);
            return;
        }
        caretaker = db.findById(Caretaker.class, chosen.getId());
        maxPetsField.setText(String.valueOf(Math.max(1, caretaker.getMaxConcurrentPets())));
        workDaysTable.setItems(FXCollections.observableArrayList(caretaker.getWorkDays()));
        timeOffTable.setItems(FXCollections.observableArrayList(caretaker.getTimeOffs()));
    }

    /** Reloads the caretaker and selects the same work day again. */
    private void reload(int selectedWorkDayId) {
        showCaretaker(caretaker);
        for (WorkDay day : workDaysTable.getItems()) {
            if (day.getId() == selectedWorkDayId) {
                workDaysTable.getSelectionModel().select(day);
            }
        }
    }

    @FXML
    private void saveMaxPets() {
        if (caretaker == null) {
            Alerts.error("Choose a caretaker first.");
            return;
        }
        try {
            Caretaker fresh = db.findById(Caretaker.class, caretaker.getId());
            fresh.setMaxConcurrentPets(Input.parseInt(maxPetsField.getText(), "Max pets at once", 1, 20));
            db.update(fresh);
            reload(0);
            Alerts.info("Saved.");
        } catch (RuntimeException e) {
            Alerts.error(e.getMessage());
        }
    }

    // ---------- work days ----------

    private void showWorkDay(WorkDay day) {
        if (day == null) {
            breaksLabel.setText("Breaks (select a work day)");
            breaksTable.getItems().clear();
            return;
        }
        dayCombo.setValue(day.getDayOfWeek());
        dayStartField.setText(day.getStartTime().toString());
        dayEndField.setText(day.getEndTime().toString());
        breaksLabel.setText("Breaks on " + day.getDayOfWeek());
        breaksTable.setItems(FXCollections.observableArrayList(day.getBreaks()));
    }

    private void readWorkDayForm(WorkDay day) {
        if (dayCombo.getValue() == null) {
            throw new IllegalArgumentException("Choose the day of the week.");
        }
        LocalTime start = Input.parseTime(dayStartField.getText(), "Start time");
        LocalTime end = Input.parseTime(dayEndField.getText(), "End time");
        if (!end.isAfter(start)) {
            throw new IllegalArgumentException("End time must be after start time.");
        }
        day.setDayOfWeek(dayCombo.getValue());
        day.setStartTime(start);
        day.setEndTime(end);
    }

    @FXML
    private void addWorkDay() {
        if (caretaker == null) {
            Alerts.error("Choose a caretaker first.");
            return;
        }
        try {
            WorkDay day = new WorkDay();
            readWorkDayForm(day);
            day.setCaretaker(caretaker);
            db.create(day);
            reload(day.getId());
        } catch (RuntimeException e) {
            Alerts.error(e.getMessage());
        }
    }

    @FXML
    private void updateWorkDay() {
        WorkDay selected = workDaysTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            Alerts.error("Select a work day first.");
            return;
        }
        try {
            WorkDay fresh = db.findById(WorkDay.class, selected.getId());
            readWorkDayForm(fresh);
            db.update(fresh);
            reload(fresh.getId());
        } catch (RuntimeException e) {
            Alerts.error(e.getMessage());
        }
    }

    @FXML
    private void deleteWorkDay() {
        WorkDay selected = workDaysTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            Alerts.error("Select a work day first.");
            return;
        }
        if (!Alerts.confirm("Delete " + selected.getDayOfWeek() + " and its breaks?")) {
            return;
        }
        try {
            db.delete(WorkDay.class, selected.getId());
            reload(0);
        } catch (RuntimeException e) {
            Alerts.error(e.getMessage());
        }
    }

    // ---------- breaks ----------

    @FXML
    private void addBreak() {
        WorkDay day = workDaysTable.getSelectionModel().getSelectedItem();
        if (day == null) {
            Alerts.error("Select a work day first.");
            return;
        }
        try {
            LocalTime start = Input.parseTime(breakStartField.getText(), "Break start");
            LocalTime end = Input.parseTime(breakEndField.getText(), "Break end");
            if (!end.isAfter(start)) {
                throw new IllegalArgumentException("Break end must be after break start.");
            }
            if (start.isBefore(day.getStartTime()) || end.isAfter(day.getEndTime())) {
                throw new IllegalArgumentException("The break must be inside the work hours "
                        + day.getStartTime() + " - " + day.getEndTime() + ".");
            }
            WorkBreak workBreak = new WorkBreak();
            workBreak.setStartTime(start);
            workBreak.setEndTime(end);
            workBreak.setWorkDay(day);
            db.create(workBreak);
            reload(day.getId());
        } catch (RuntimeException e) {
            Alerts.error(e.getMessage());
        }
    }

    @FXML
    private void deleteBreak() {
        WorkDay day = workDaysTable.getSelectionModel().getSelectedItem();
        WorkBreak selected = breaksTable.getSelectionModel().getSelectedItem();
        if (day == null || selected == null) {
            Alerts.error("Select a break first.");
            return;
        }
        try {
            db.delete(WorkBreak.class, selected.getId());
            reload(day.getId());
        } catch (RuntimeException e) {
            Alerts.error(e.getMessage());
        }
    }

    // ---------- vacations and unavailable days ----------

    @FXML
    private void addTimeOff() {
        if (caretaker == null) {
            Alerts.error("Choose a caretaker first.");
            return;
        }
        try {
            LocalDate start = offStartPicker.getValue();
            LocalDate end = offEndPicker.getValue();
            if (start == null || end == null || offTypeCombo.getValue() == null) {
                throw new IllegalArgumentException("Choose the start date, end date and type.");
            }
            if (end.isBefore(start)) {
                throw new IllegalArgumentException("End date cannot be before start date.");
            }
            TimeOff timeOff = new TimeOff();
            timeOff.setStartDate(start);
            timeOff.setEndDate(end);
            timeOff.setType(offTypeCombo.getValue());
            timeOff.setReason(Input.optional(offReasonField.getText()));
            timeOff.setCaretaker(caretaker);
            db.create(timeOff);
            reload(0);
        } catch (RuntimeException e) {
            Alerts.error(e.getMessage());
        }
    }

    @FXML
    private void deleteTimeOff() {
        TimeOff selected = timeOffTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            Alerts.error("Select a vacation / unavailable period first.");
            return;
        }
        try {
            db.delete(TimeOff.class, selected.getId());
            reload(0);
        } catch (RuntimeException e) {
            Alerts.error(e.getMessage());
        }
    }

    // ---------- free slots ----------

    @FXML
    private void showFreeSlots() {
        PetService chosen = slotServiceCombo.getValue();
        LocalDate date = slotDatePicker.getValue();
        if (chosen == null || date == null) {
            Alerts.error("Choose a service and a date.");
            return;
        }
        try {
            PetService service = db.findById(PetService.class, chosen.getId());
            List<FreeSlot> slots = FreeSlotCalculator.findFreeSlots(service, date, db.getReservationsOnDate(date),
                    LocalDateTime.now());
            freeSlotsList.setItems(FXCollections.observableArrayList(slots));
            freeSlotsList.setPlaceholder(new Label("No free slots on " + date + "."));
        } catch (RuntimeException e) {
            Alerts.error(e.getMessage());
        }
    }
}
