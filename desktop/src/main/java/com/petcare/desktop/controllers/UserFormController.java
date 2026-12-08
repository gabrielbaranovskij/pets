package com.petcare.desktop.controllers;

import com.petcare.desktop.hibernate.CustomHibernate;
import com.petcare.desktop.model.*;
import com.petcare.desktop.utils.Alerts;
import com.petcare.desktop.utils.Input;
import com.petcare.desktop.utils.PasswordUtils;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.stage.Stage;

import java.time.LocalDate;

/**
 * Separate window for creating or editing one user of any type.
 * Only the parts that belong to the user type are shown (owner address, caretaker details, company).
 */
public class UserFormController {

    @FXML
    private Label titleLabel;
    @FXML
    private TextField usernameField;
    @FXML
    private Label passwordLabel;
    @FXML
    private PasswordField passwordField;
    @FXML
    private TextField nameField;
    @FXML
    private TextField surnameField;
    @FXML
    private TextField emailField;
    @FXML
    private TextField phoneField;
    @FXML
    private GridPane companyGrid;
    @FXML
    private ComboBox<Company> companyCombo;
    @FXML
    private GridPane ownerGrid;
    @FXML
    private DatePicker birthDatePicker;
    @FXML
    private TextField streetField;
    @FXML
    private TextField cityField;
    @FXML
    private TextField postalCodeField;
    @FXML
    private TextField countryField;
    @FXML
    private TextField latitudeField;
    @FXML
    private TextField longitudeField;
    @FXML
    private GridPane caretakerGrid;
    @FXML
    private DatePicker employmentDatePicker;
    @FXML
    private TextField maxPetsField;
    @FXML
    private TextArea bioArea;

    private User user;
    private CustomHibernate db;

    public void setUser(User user, CustomHibernate db) {
        this.user = user;
        this.db = db;
        boolean isNew = user.getId() == 0;
        titleLabel.setText((isNew ? "New " : "Edit ") + user.getClass().getSimpleName());
        passwordLabel.setText(isNew ? "Password*" : "New password");
        passwordField.setPromptText(isNew ? "" : "leave empty to keep");

        show(ownerGrid, user instanceof PetOwner);
        show(caretakerGrid, user instanceof Caretaker);
        show(companyGrid, user instanceof Caretaker || user instanceof CompanyManager);
        companyCombo.getItems().setAll(db.findAll(Company.class));

        fillCommonFields();
        if (user instanceof PetOwner owner) {
            fillOwnerFields(owner);
        }
        if (user instanceof Caretaker caretaker) {
            fillCaretakerFields(caretaker);
            selectCompany(caretaker.getCompany());
        }
        if (user instanceof CompanyManager manager) {
            selectCompany(manager.getCompany());
        }
    }

    private void show(Node node, boolean visible) {
        node.setVisible(visible);
        node.setManaged(visible);
    }

    private void selectCompany(Company company) {
        if (company == null) {
            return;
        }
        for (Company item : companyCombo.getItems()) {
            if (item.getId() == company.getId()) {
                companyCombo.setValue(item);
            }
        }
    }

    private void fillCommonFields() {
        usernameField.setText(user.getUsername());
        nameField.setText(user.getName());
        surnameField.setText(user.getSurname());
        emailField.setText(user.getEmail());
        phoneField.setText(user.getPhone());
    }

    private void fillOwnerFields(PetOwner owner) {
        birthDatePicker.setValue(owner.getBirthDate());
        Address address = owner.getAddress();
        if (address != null) {
            streetField.setText(address.getStreet());
            cityField.setText(address.getCity());
            postalCodeField.setText(address.getPostalCode());
            countryField.setText(address.getCountry());
            latitudeField.setText(String.valueOf(address.getLatitude()));
            longitudeField.setText(String.valueOf(address.getLongitude()));
        }
    }

    private void fillCaretakerFields(Caretaker caretaker) {
        employmentDatePicker.setValue(caretaker.getEmploymentDate());
        maxPetsField.setText(String.valueOf(Math.max(1, caretaker.getMaxConcurrentPets())));
        bioArea.setText(caretaker.getBio());
    }

    @FXML
    private void save() {
        try {
            readCommonFields();
            if (user instanceof PetOwner owner) {
                readOwnerFields(owner);
            }
            if (user instanceof Caretaker caretaker) {
                readCaretakerFields(caretaker);
                caretaker.setCompany(requireCompany());
            }
            if (user instanceof CompanyManager manager) {
                manager.setCompany(requireCompany());
            }
            if (user.getId() == 0) {
                db.create(user);
            } else {
                db.update(user);
            }
            close();
        } catch (RuntimeException e) {
            Alerts.error(e.getMessage());
        }
    }

    private void readCommonFields() {
        String username = Input.required(usernameField.getText(), "Username");
        User sameName = db.findUserByUsername(username);
        if (sameName != null && sameName.getId() != user.getId()) {
            throw new IllegalArgumentException("Username " + username + " is already taken.");
        }
        String password = passwordField.getText();
        if (user.getId() == 0 && (password == null || password.length() < 4)) {
            throw new IllegalArgumentException("Password must have at least 4 characters.");
        }
        String email = Input.optional(emailField.getText());
        if (email != null && !email.contains("@")) {
            throw new IllegalArgumentException("Email must contain @.");
        }
        user.setUsername(username);
        if (password != null && !password.isEmpty()) {
            user.setPasswordHash(PasswordUtils.hash(password));
        }
        user.setName(Input.required(nameField.getText(), "Name"));
        user.setSurname(Input.optional(surnameField.getText()));
        user.setEmail(email);
        user.setPhone(Input.optional(phoneField.getText()));
    }

    private void readOwnerFields(PetOwner owner) {
        if (birthDatePicker.getValue() != null && birthDatePicker.getValue().isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Birth date cannot be in the future.");
        }
        owner.setBirthDate(birthDatePicker.getValue());
        Address address = owner.getAddress() == null ? new Address() : owner.getAddress();
        address.setStreet(Input.optional(streetField.getText()));
        address.setCity(Input.optional(cityField.getText()));
        address.setPostalCode(Input.optional(postalCodeField.getText()));
        address.setCountry(Input.optional(countryField.getText()));
        address.setLatitude(Input.parseOptionalDouble(latitudeField.getText(), "Latitude", -90, 90));
        address.setLongitude(Input.parseOptionalDouble(longitudeField.getText(), "Longitude", -180, 180));
        owner.setAddress(address);
    }

    private void readCaretakerFields(Caretaker caretaker) {
        caretaker.setEmploymentDate(employmentDatePicker.getValue());
        caretaker.setMaxConcurrentPets(Input.parseInt(maxPetsField.getText(), "Max pets at once", 1, 20));
        caretaker.setBio(Input.optional(bioArea.getText()));
    }

    private Company requireCompany() {
        if (companyCombo.getValue() == null) {
            throw new IllegalArgumentException("Choose a company.");
        }
        return companyCombo.getValue();
    }

    @FXML
    private void close() {
        ((Stage) usernameField.getScene().getWindow()).close();
    }
}
