package com.petcare.desktop.controllers;

import com.petcare.desktop.hibernate.CustomHibernate;
import com.petcare.desktop.model.*;
import com.petcare.desktop.utils.Alerts;
import com.petcare.desktop.utils.Input;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.FlowPane;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Services tab (requirement 7): create and edit services, price, allowed species and sizes,
 * caretakers, "temporarily unavailable", delete (or mark inactive) and the reservation history.
 * A company manager only sees and edits services of their own company.
 */
public class ServicesController {

    @FXML
    private TableView<PetService> servicesTable;
    @FXML
    private TableColumn<PetService, String> idColumn;
    @FXML
    private TableColumn<PetService, String> titleColumn;
    @FXML
    private TableColumn<PetService, String> typeColumn;
    @FXML
    private TableColumn<PetService, String> priceColumn;
    @FXML
    private TableColumn<PetService, String> durationColumn;
    @FXML
    private TableColumn<PetService, String> companyColumn;
    @FXML
    private TableColumn<PetService, String> activeColumn;
    @FXML
    private TableColumn<PetService, String> unavailableColumn;
    @FXML
    private TextField titleField;
    @FXML
    private TextArea descriptionArea;
    @FXML
    private ComboBox<ServiceType> typeCombo;
    @FXML
    private ComboBox<ServiceLocation> locationCombo;
    @FXML
    private TextField priceField;
    @FXML
    private TextField durationField;
    @FXML
    private ComboBox<Company> companyCombo;
    @FXML
    private FlowPane speciesBox;
    @FXML
    private FlowPane sizesBox;
    @FXML
    private CheckBox activeCheck;
    @FXML
    private CheckBox unavailableCheck;
    @FXML
    private ListView<Caretaker> caretakersList;
    @FXML
    private Label historyLabel;
    @FXML
    private TableView<Reservation> historyTable;
    @FXML
    private TableColumn<Reservation, String> historyIdColumn;
    @FXML
    private TableColumn<Reservation, String> historyStartColumn;
    @FXML
    private TableColumn<Reservation, String> historyOwnerColumn;
    @FXML
    private TableColumn<Reservation, String> historyPetColumn;
    @FXML
    private TableColumn<Reservation, String> historyCaretakerColumn;
    @FXML
    private TableColumn<Reservation, String> historyStatusColumn;
    @FXML
    private TableColumn<Reservation, String> historyPriceColumn;

    /** One CheckBox per species / size, created in initialize(). */
    private final Map<PetSpecies, CheckBox> speciesChecks = new EnumMap<>(PetSpecies.class);
    private final Map<PetSize, CheckBox> sizeChecks = new EnumMap<>(PetSize.class);

    private CustomHibernate db;
    /** The manager's company, or null for the administrator (all companies). */
    private Company ownCompany;

    public void init(User currentUser, CustomHibernate db) {
        this.db = db;
        if (currentUser instanceof CompanyManager manager) {
            ownCompany = manager.getCompany();
            companyCombo.setDisable(true);
        }
    }

    @FXML
    private void initialize() {
        idColumn.setCellValueFactory(row -> new SimpleStringProperty(String.valueOf(row.getValue().getId())));
        titleColumn.setCellValueFactory(row -> new SimpleStringProperty(row.getValue().getTitle()));
        typeColumn.setCellValueFactory(row -> new SimpleStringProperty(String.valueOf(row.getValue().getServiceType())));
        priceColumn.setCellValueFactory(row -> new SimpleStringProperty(String.valueOf(row.getValue().getPrice())));
        durationColumn.setCellValueFactory(row -> new SimpleStringProperty(
                String.valueOf(row.getValue().getDurationMinutes())));
        companyColumn.setCellValueFactory(row -> new SimpleStringProperty(row.getValue().getCompany().getName()));
        activeColumn.setCellValueFactory(row -> new SimpleStringProperty(row.getValue().isActive() ? "yes" : "no"));
        unavailableColumn.setCellValueFactory(row -> new SimpleStringProperty(
                row.getValue().isTemporarilyUnavailable() ? "yes" : ""));

        historyIdColumn.setCellValueFactory(row -> new SimpleStringProperty(String.valueOf(row.getValue().getId())));
        historyStartColumn.setCellValueFactory(row -> new SimpleStringProperty(row.getValue().getStartTime().toString()));
        historyOwnerColumn.setCellValueFactory(row -> new SimpleStringProperty(row.getValue().getPetOwner().getName()
                + " " + row.getValue().getPetOwner().getSurname()));
        historyPetColumn.setCellValueFactory(row -> new SimpleStringProperty(row.getValue().getPet().getName()));
        historyCaretakerColumn.setCellValueFactory(row -> new SimpleStringProperty(
                row.getValue().getCaretaker() == null ? "" : row.getValue().getCaretaker().getName()));
        historyStatusColumn.setCellValueFactory(row -> new SimpleStringProperty(row.getValue().getStatus().toString()));
        historyPriceColumn.setCellValueFactory(row -> new SimpleStringProperty(String.valueOf(row.getValue().getPrice())));

        typeCombo.getItems().setAll(ServiceType.values());
        locationCombo.getItems().setAll(ServiceLocation.values());
        for (PetSpecies species : PetSpecies.values()) {
            CheckBox check = new CheckBox(species.name());
            speciesChecks.put(species, check);
            speciesBox.getChildren().add(check);
        }
        for (PetSize size : PetSize.values()) {
            CheckBox check = new CheckBox(size.name());
            sizeChecks.put(size, check);
            sizesBox.getChildren().add(check);
        }
        activeCheck.setSelected(true);
        caretakersList.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);

        companyCombo.valueProperty().addListener((obs, old, company) -> loadCaretakersOf(company));
        servicesTable.getSelectionModel().selectedItemProperty().addListener((obs, old, service) -> showService(service));
    }

    public void refresh() {
        if (ownCompany == null) {
            companyCombo.getItems().setAll(db.findAll(Company.class));
        } else {
            companyCombo.getItems().setAll(db.findById(Company.class, ownCompany.getId()));
            companyCombo.setValue(companyCombo.getItems().get(0));
        }
        servicesTable.setItems(FXCollections.observableArrayList(db.getServices(ownCompany)));
    }

    private void loadCaretakersOf(Company company) {
        if (company == null) {
            caretakersList.getItems().clear();
        } else {
            caretakersList.getItems().setAll(db.getCaretakers(company));
        }
    }

    private void showService(PetService service) {
        if (service == null) {
            historyTable.getItems().clear();
            historyLabel.setText("Reservation history (select a service)");
            return;
        }
        fillForm(service);
        historyLabel.setText("Reservation history of " + service.getTitle());
        historyTable.setItems(FXCollections.observableArrayList(db.getReservations(null, null, service)));
    }

    private void fillForm(PetService service) {
        titleField.setText(service.getTitle());
        descriptionArea.setText(service.getDescription());
        typeCombo.setValue(service.getServiceType());
        locationCombo.setValue(service.getLocation());
        priceField.setText(String.valueOf(service.getPrice()));
        durationField.setText(String.valueOf(service.getDurationMinutes()));
        for (Company company : companyCombo.getItems()) {
            if (company.getId() == service.getCompany().getId()) {
                companyCombo.setValue(company);
            }
        }
        for (PetSpecies species : speciesChecks.keySet()) {
            speciesChecks.get(species).setSelected(service.getAllowedSpecies().contains(species));
        }
        for (PetSize size : sizeChecks.keySet()) {
            sizeChecks.get(size).setSelected(service.getAllowedSizes().contains(size));
        }
        activeCheck.setSelected(service.isActive());
        unavailableCheck.setSelected(service.isTemporarilyUnavailable());
        selectCaretakers(service.getCaretakers());
    }

    private void selectCaretakers(List<Caretaker> assigned) {
        caretakersList.getSelectionModel().clearSelection();
        for (int i = 0; i < caretakersList.getItems().size(); i++) {
            for (Caretaker caretaker : assigned) {
                if (caretaker.getId() == caretakersList.getItems().get(i).getId()) {
                    caretakersList.getSelectionModel().select(i);
                }
            }
        }
    }

    @FXML
    private void clearForm() {
        servicesTable.getSelectionModel().clearSelection();
        titleField.clear();
        descriptionArea.clear();
        typeCombo.setValue(null);
        locationCombo.setValue(null);
        priceField.clear();
        durationField.clear();
        for (CheckBox check : speciesChecks.values()) {
            check.setSelected(false);
        }
        for (CheckBox check : sizeChecks.values()) {
            check.setSelected(false);
        }
        activeCheck.setSelected(true);
        unavailableCheck.setSelected(false);
        caretakersList.getSelectionModel().clearSelection();
    }

    /** Copies the form into the service; throws IllegalArgumentException if the input is wrong. */
    private void readForm(PetService service) {
        service.setTitle(Input.required(titleField.getText(), "Title"));
        service.setDescription(Input.optional(descriptionArea.getText()));
        if (typeCombo.getValue() == null || locationCombo.getValue() == null) {
            throw new IllegalArgumentException("Choose the service type and location.");
        }
        if (companyCombo.getValue() == null) {
            throw new IllegalArgumentException("Choose a company.");
        }
        service.setServiceType(typeCombo.getValue());
        service.setLocation(locationCombo.getValue());
        service.setPrice(Input.parseDouble(priceField.getText(), "Price", 0, 10000));
        service.setDurationMinutes(Input.parseInt(durationField.getText(), "Duration", 5, 1440));
        service.setCompany(companyCombo.getValue());

        service.getAllowedSpecies().clear();
        for (PetSpecies species : speciesChecks.keySet()) {
            if (speciesChecks.get(species).isSelected()) {
                service.getAllowedSpecies().add(species);
            }
        }
        service.getAllowedSizes().clear();
        for (PetSize size : sizeChecks.keySet()) {
            if (sizeChecks.get(size).isSelected()) {
                service.getAllowedSizes().add(size);
            }
        }
        if (service.getAllowedSpecies().isEmpty() || service.getAllowedSizes().isEmpty()) {
            throw new IllegalArgumentException("Choose at least one species and one size.");
        }
        service.setActive(activeCheck.isSelected());
        service.setTemporarilyUnavailable(unavailableCheck.isSelected());
        service.setCaretakers(new ArrayList<>(caretakersList.getSelectionModel().getSelectedItems()));
    }

    @FXML
    private void addService() {
        try {
            PetService service = new PetService();
            readForm(service);
            db.create(service);
            refresh();
        } catch (RuntimeException e) {
            Alerts.error(e.getMessage());
        }
    }

    @FXML
    private void updateService() {
        PetService selected = servicesTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            Alerts.error("Select a service first.");
            return;
        }
        try {
            PetService fresh = db.findById(PetService.class, selected.getId());
            readForm(fresh);
            db.update(fresh);
            refresh();
        } catch (RuntimeException e) {
            Alerts.error(e.getMessage());
        }
    }

    /** Requirement 7: a service with reservations is only marked inactive. */
    @FXML
    private void deleteService() {
        PetService selected = servicesTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            Alerts.error("Select a service first.");
            return;
        }
        if (!Alerts.confirm("Delete service " + selected.getTitle() + "?")) {
            return;
        }
        try {
            boolean deleted = db.deleteServiceOrMarkInactive(selected.getId());
            if (!deleted) {
                Alerts.info("The service has reservations, so it was not deleted. It is now marked inactive.");
            }
            clearForm();
            refresh();
        } catch (RuntimeException e) {
            Alerts.error(e.getMessage());
        }
    }
}
