package com.petcare.desktop.controllers;

import com.petcare.desktop.hibernate.CustomHibernate;
import com.petcare.desktop.model.Address;
import com.petcare.desktop.model.Company;
import com.petcare.desktop.model.User;
import com.petcare.desktop.utils.Alerts;
import com.petcare.desktop.utils.Input;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;

/**
 * Companies tab (administrator only): companies with their address.
 */
public class CompaniesController {

    @FXML
    private TableView<Company> companiesTable;
    @FXML
    private TableColumn<Company, String> idColumn;
    @FXML
    private TableColumn<Company, String> nameColumn;
    @FXML
    private TableColumn<Company, String> codeColumn;
    @FXML
    private TableColumn<Company, String> cityColumn;
    @FXML
    private TableColumn<Company, String> websiteColumn;
    @FXML
    private TableColumn<Company, String> ratingColumn;
    @FXML
    private TextField nameField;
    @FXML
    private TextField codeField;
    @FXML
    private TextField websiteField;
    @FXML
    private TextArea descriptionArea;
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

    private CustomHibernate db;

    public void init(User currentUser, CustomHibernate db) {
        this.db = db;
    }

    @FXML
    private void initialize() {
        idColumn.setCellValueFactory(row -> new SimpleStringProperty(String.valueOf(row.getValue().getId())));
        nameColumn.setCellValueFactory(row -> new SimpleStringProperty(row.getValue().getName()));
        codeColumn.setCellValueFactory(row -> new SimpleStringProperty(row.getValue().getCompanyCode()));
        cityColumn.setCellValueFactory(row -> new SimpleStringProperty(
                row.getValue().getAddress() == null ? "" : row.getValue().getAddress().getCity()));
        websiteColumn.setCellValueFactory(row -> new SimpleStringProperty(row.getValue().getWebsite()));
        ratingColumn.setCellValueFactory(row -> new SimpleStringProperty(
                String.format("%.1f", row.getValue().getRating())));
        companiesTable.getSelectionModel().selectedItemProperty().addListener((obs, old, company) -> fillForm(company));
    }

    public void refresh() {
        companiesTable.setItems(FXCollections.observableArrayList(db.findAll(Company.class)));
    }

    private void fillForm(Company company) {
        if (company == null) {
            return;
        }
        nameField.setText(company.getName());
        codeField.setText(company.getCompanyCode());
        websiteField.setText(company.getWebsite());
        descriptionArea.setText(company.getDescription());
        Address address = company.getAddress();
        if (address != null) {
            streetField.setText(address.getStreet());
            cityField.setText(address.getCity());
            postalCodeField.setText(address.getPostalCode());
            countryField.setText(address.getCountry());
            latitudeField.setText(String.valueOf(address.getLatitude()));
            longitudeField.setText(String.valueOf(address.getLongitude()));
        }
    }

    @FXML
    private void clearForm() {
        companiesTable.getSelectionModel().clearSelection();
        for (TextField field : new TextField[]{nameField, codeField, websiteField, streetField, cityField,
                postalCodeField, countryField, latitudeField, longitudeField}) {
            field.clear();
        }
        descriptionArea.clear();
    }

    /** Copies the form into the company; throws IllegalArgumentException if the input is wrong. */
    private void readForm(Company company) {
        company.setName(Input.required(nameField.getText(), "Name"));
        company.setCompanyCode(Input.optional(codeField.getText()));
        company.setWebsite(Input.optional(websiteField.getText()));
        company.setDescription(Input.optional(descriptionArea.getText()));
        Address address = company.getAddress() == null ? new Address() : company.getAddress();
        address.setStreet(Input.optional(streetField.getText()));
        address.setCity(Input.required(cityField.getText(), "City"));
        address.setPostalCode(Input.optional(postalCodeField.getText()));
        address.setCountry(Input.optional(countryField.getText()));
        address.setLatitude(Input.parseOptionalDouble(latitudeField.getText(), "Latitude", -90, 90));
        address.setLongitude(Input.parseOptionalDouble(longitudeField.getText(), "Longitude", -180, 180));
        company.setAddress(address);
    }

    @FXML
    private void addCompany() {
        try {
            Company company = new Company();
            readForm(company);
            db.create(company);
            refresh();
        } catch (RuntimeException e) {
            Alerts.error(e.getMessage());
        }
    }

    @FXML
    private void updateCompany() {
        Company selected = companiesTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            Alerts.error("Select a company first.");
            return;
        }
        try {
            Company fresh = db.findById(Company.class, selected.getId());
            readForm(fresh);
            db.update(fresh);
            refresh();
        } catch (RuntimeException e) {
            Alerts.error(e.getMessage());
        }
    }

    @FXML
    private void deleteCompany() {
        Company selected = companiesTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            Alerts.error("Select a company first.");
            return;
        }
        if (!Alerts.confirm("Delete company " + selected.getName() + " and all its services?")) {
            return;
        }
        try {
            db.delete(Company.class, selected.getId());
            clearForm();
            refresh();
        } catch (RuntimeException e) {
            Alerts.error(e.getMessage() + "\n\nA company that still has caretakers, managers or reserved services "
                    + "cannot be deleted.");
        }
    }
}
