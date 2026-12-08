package com.petcare.desktop.controllers;

import com.petcare.desktop.PetCareApp;
import com.petcare.desktop.hibernate.CustomHibernate;
import com.petcare.desktop.model.*;
import com.petcare.desktop.utils.Alerts;
import com.petcare.desktop.utils.Input;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.IOException;
import java.time.LocalDate;

/**
 * Users tab (administrator only): all users, block / unblock, pets of the selected pet owner.
 * Creating and editing a user happens in a separate window (UserFormController).
 */
public class UsersController {

    @FXML
    private TableView<User> usersTable;
    @FXML
    private TableColumn<User, String> userIdColumn;
    @FXML
    private TableColumn<User, String> usernameColumn;
    @FXML
    private TableColumn<User, String> userTypeColumn;
    @FXML
    private TableColumn<User, String> nameColumn;
    @FXML
    private TableColumn<User, String> surnameColumn;
    @FXML
    private TableColumn<User, String> emailColumn;
    @FXML
    private TableColumn<User, String> phoneColumn;
    @FXML
    private TableColumn<User, String> companyColumn;
    @FXML
    private TableColumn<User, String> blockedColumn;

    @FXML
    private Label petsLabel;
    @FXML
    private HBox petsBox;
    @FXML
    private TableView<Pet> petsTable;
    @FXML
    private TableColumn<Pet, String> petNameColumn;
    @FXML
    private TableColumn<Pet, String> petSpeciesColumn;
    @FXML
    private TableColumn<Pet, String> petSizeColumn;
    @FXML
    private TableColumn<Pet, String> petBreedColumn;
    @FXML
    private TableColumn<Pet, String> petBirthDateColumn;
    @FXML
    private TableColumn<Pet, String> petNotesColumn;
    @FXML
    private TextField petNameField;
    @FXML
    private ComboBox<PetSpecies> petSpeciesCombo;
    @FXML
    private ComboBox<PetSize> petSizeCombo;
    @FXML
    private TextField petBreedField;
    @FXML
    private DatePicker petBirthDatePicker;
    @FXML
    private TextArea petNotesArea;

    private User currentUser;
    private CustomHibernate db;
    private PetOwner selectedOwner;

    public void init(User currentUser, CustomHibernate db) {
        this.currentUser = currentUser;
        this.db = db;
    }

    @FXML
    private void initialize() {
        userIdColumn.setCellValueFactory(row -> new SimpleStringProperty(String.valueOf(row.getValue().getId())));
        usernameColumn.setCellValueFactory(row -> new SimpleStringProperty(row.getValue().getUsername()));
        userTypeColumn.setCellValueFactory(row -> new SimpleStringProperty(row.getValue().getClass().getSimpleName()));
        nameColumn.setCellValueFactory(row -> new SimpleStringProperty(row.getValue().getName()));
        surnameColumn.setCellValueFactory(row -> new SimpleStringProperty(row.getValue().getSurname()));
        emailColumn.setCellValueFactory(row -> new SimpleStringProperty(row.getValue().getEmail()));
        phoneColumn.setCellValueFactory(row -> new SimpleStringProperty(row.getValue().getPhone()));
        companyColumn.setCellValueFactory(row -> new SimpleStringProperty(companyName(row.getValue())));
        blockedColumn.setCellValueFactory(row -> new SimpleStringProperty(row.getValue().isBlocked() ? "yes" : ""));

        petNameColumn.setCellValueFactory(row -> new SimpleStringProperty(row.getValue().getName()));
        petSpeciesColumn.setCellValueFactory(row -> new SimpleStringProperty(String.valueOf(row.getValue().getSpecies())));
        petSizeColumn.setCellValueFactory(row -> new SimpleStringProperty(String.valueOf(row.getValue().getSize())));
        petBreedColumn.setCellValueFactory(row -> new SimpleStringProperty(row.getValue().getBreed()));
        petBirthDateColumn.setCellValueFactory(row -> new SimpleStringProperty(
                row.getValue().getBirthDate() == null ? "" : row.getValue().getBirthDate().toString()));
        petNotesColumn.setCellValueFactory(row -> new SimpleStringProperty(row.getValue().getNotes()));

        petSpeciesCombo.getItems().setAll(PetSpecies.values());
        petSizeCombo.getItems().setAll(PetSize.values());

        usersTable.getSelectionModel().selectedItemProperty().addListener((obs, old, user) -> showPetsOf(user));
        petsTable.getSelectionModel().selectedItemProperty().addListener((obs, old, pet) -> fillPetForm(pet));
        showPetsOf(null);
    }

    public void refresh() {
        usersTable.setItems(FXCollections.observableArrayList(db.findAll(User.class)));
    }

    private String companyName(User user) {
        if (user instanceof Caretaker caretaker && caretaker.getCompany() != null) {
            return caretaker.getCompany().getName();
        }
        if (user instanceof CompanyManager manager && manager.getCompany() != null) {
            return manager.getCompany().getName();
        }
        return "";
    }

    // ---------- users ----------

    @FXML
    private void newPetOwner() {
        openUserForm(new PetOwner());
    }

    @FXML
    private void newCaretaker() {
        openUserForm(new Caretaker());
    }

    @FXML
    private void newManager() {
        openUserForm(new CompanyManager());
    }

    @FXML
    private void newAdministrator() {
        openUserForm(new Administrator());
    }

    @FXML
    private void editUser() {
        User selected = usersTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            Alerts.error("Select a user first.");
            return;
        }
        // edit the newest copy from the database, not the one shown in the table
        openUserForm(db.findById(User.class, selected.getId()));
    }

    /** Opens the create / edit form in a second window and waits until it is closed. */
    private void openUserForm(User user) {
        try {
            FXMLLoader loader = new FXMLLoader(PetCareApp.class.getResource("user-form.fxml"));
            Stage stage = new Stage();
            stage.setScene(PetCareApp.styledScene(loader.load()));
            UserFormController form = loader.getController();
            form.setUser(user, db);
            stage.setTitle(user.getId() == 0 ? "New " + user.getClass().getSimpleName() : "Edit " + user.getUsername());
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.showAndWait();
            refresh();
        } catch (IOException e) {
            Alerts.error("Cannot open the user form: " + e.getMessage());
        }
    }

    @FXML
    private void deleteUser() {
        User selected = usersTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            Alerts.error("Select a user first.");
            return;
        }
        if (selected.getId() == currentUser.getId()) {
            Alerts.error("You cannot delete yourself.");
            return;
        }
        if (!Alerts.confirm("Delete user " + selected.getUsername() + "?")) {
            return;
        }
        try {
            db.delete(User.class, selected.getId());
            refresh();
        } catch (RuntimeException e) {
            Alerts.error(e.getMessage() + "\n\nA user with reservations, messages or reviews cannot be deleted. "
                    + "Block the user instead.");
        }
    }

    @FXML
    private void toggleBlocked() {
        User selected = usersTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            Alerts.error("Select a user first.");
            return;
        }
        if (selected.getId() == currentUser.getId()) {
            Alerts.error("You cannot block yourself.");
            return;
        }
        try {
            User fresh = db.findById(User.class, selected.getId());
            fresh.setBlocked(!fresh.isBlocked());
            db.update(fresh);
            refresh();
        } catch (RuntimeException e) {
            Alerts.error(e.getMessage());
        }
    }

    // ---------- pets of the selected owner ----------

    private void showPetsOf(User user) {
        clearPetForm();
        if (user instanceof PetOwner) {
            selectedOwner = db.findById(PetOwner.class, user.getId());
            petsLabel.setText("Pets of " + selectedOwner.getName() + " " + selectedOwner.getSurname());
            petsTable.setItems(FXCollections.observableArrayList(selectedOwner.getPets()));
            petsBox.setDisable(false);
        } else {
            selectedOwner = null;
            petsLabel.setText("Pets (select a pet owner)");
            petsTable.getItems().clear();
            petsBox.setDisable(true);
        }
    }

    private void fillPetForm(Pet pet) {
        if (pet == null) {
            return;
        }
        petNameField.setText(pet.getName());
        petSpeciesCombo.setValue(pet.getSpecies());
        petSizeCombo.setValue(pet.getSize());
        petBreedField.setText(pet.getBreed());
        petBirthDatePicker.setValue(pet.getBirthDate());
        petNotesArea.setText(pet.getNotes());
    }

    private void clearPetForm() {
        petNameField.clear();
        petSpeciesCombo.setValue(null);
        petSizeCombo.setValue(null);
        petBreedField.clear();
        petBirthDatePicker.setValue(null);
        petNotesArea.clear();
    }

    /** Copies the form into the pet; throws IllegalArgumentException if the input is wrong. */
    private void readPetForm(Pet pet) {
        pet.setName(Input.required(petNameField.getText(), "Name"));
        if (petSpeciesCombo.getValue() == null || petSizeCombo.getValue() == null) {
            throw new IllegalArgumentException("Choose species and size.");
        }
        if (petBirthDatePicker.getValue() != null && petBirthDatePicker.getValue().isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Birth date cannot be in the future.");
        }
        pet.setSpecies(petSpeciesCombo.getValue());
        pet.setSize(petSizeCombo.getValue());
        pet.setBreed(Input.optional(petBreedField.getText()));
        pet.setBirthDate(petBirthDatePicker.getValue());
        pet.setNotes(Input.optional(petNotesArea.getText()));
    }

    @FXML
    private void addPet() {
        try {
            Pet pet = new Pet();
            readPetForm(pet);
            pet.setOwner(selectedOwner);
            db.create(pet);
            showPetsOf(selectedOwner);
        } catch (RuntimeException e) {
            Alerts.error(e.getMessage());
        }
    }

    @FXML
    private void updatePet() {
        Pet selected = petsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            Alerts.error("Select a pet first.");
            return;
        }
        try {
            Pet fresh = db.findById(Pet.class, selected.getId());
            readPetForm(fresh);
            db.update(fresh);
            showPetsOf(selectedOwner);
        } catch (RuntimeException e) {
            Alerts.error(e.getMessage());
        }
    }

    @FXML
    private void deletePet() {
        Pet selected = petsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            Alerts.error("Select a pet first.");
            return;
        }
        if (!selected.getReservations().isEmpty()) {
            Alerts.error(selected.getName() + " has reservations, so it cannot be deleted.");
            return;
        }
        if (!Alerts.confirm("Delete pet " + selected.getName() + "?")) {
            return;
        }
        try {
            db.delete(Pet.class, selected.getId());
            showPetsOf(selectedOwner);
        } catch (RuntimeException e) {
            Alerts.error(e.getMessage());
        }
    }
}
