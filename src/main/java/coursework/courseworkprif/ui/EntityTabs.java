package coursework.courseworkprif.ui;

import coursework.courseworkprif.hibernate.CustomHibernate;
import coursework.courseworkprif.model.*;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

import static coursework.courseworkprif.ui.FieldSpec.*;

/** Builds every CrudTab with its field specs, grouped into an outer TabPane with an inner TabPane per group. */
public final class EntityTabs {

    public record Built(TabPane pane, List<CrudTab<?>> tabs) {
        public void refreshAll() {
            tabs.forEach(CrudTab::refresh);
        }

        public void clearAll() {
            tabs.forEach(CrudTab::clear);
        }
    }

    private static final Set<String> MANAGER_GROUPS =
            Set.of("Services", "Schedule", "Reservations", "Reports", "Feedback");

    private final CustomHibernate db;

    private EntityTabs(CustomHibernate db) {
        this.db = db;
    }

    /** Administrators get every group; company managers only the groups for running their services. */
    public static Built build(CustomHibernate db, User user) {
        Map<String, List<CrudTab<?>>> groups = new EntityTabs(db).groups();
        TabPane outer = new TabPane();
        outer.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        List<CrudTab<?>> shown = new ArrayList<>();
        groups.forEach((name, tabs) -> {
            if (user instanceof Administrator || MANAGER_GROUPS.contains(name)) {
                outer.getTabs().add(groupTab(name, tabs));
                shown.addAll(tabs);
            }
        });
        return new Built(outer, shown);
    }

    /** Every group with all of its tabs, regardless of role. */
    public static Map<String, List<CrudTab<?>>> allGroups(CustomHibernate db) {
        return new EntityTabs(db).groups();
    }

    private static Tab groupTab(String name, List<CrudTab<?>> tabs) {
        TabPane inner = new TabPane();
        inner.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        inner.getTabs().addAll(tabs);
        Tab tab = new Tab(name, inner);
        tab.setClosable(false);
        return tab;
    }

    private Map<String, List<CrudTab<?>>> groups() {
        Map<String, List<CrudTab<?>>> groups = new LinkedHashMap<>();
        groups.put("Users", List.of(petOwners(), caretakers(), managers(), administrators()));
        groups.put("Companies", List.of(companies(), addresses()));
        groups.put("Pets", List.of(pets()));
        groups.put("Services", List.of(services()));
        groups.put("Schedule", List.of(workDays(), workBreaks(), timeOffs()));
        groups.put("Reservations", List.of(reservations(), statusChanges(), messages()));
        groups.put("Reports", List.of(reports(), photos(), incidents()));
        groups.put("Feedback", List.of(reviews(), comments()));
        return groups;
    }

    private <T> CrudTab<T> tab(String title, Class<T> type, Supplier<T> factory, List<FieldSpec<T>> specs) {
        return new CrudTab<>(db, type, title, factory, specs, Operations.standard(db, type));
    }

    @SafeVarargs
    private static <U extends User> List<FieldSpec<U>> userFields(FieldSpec<U>... extra) {
        List<FieldSpec<U>> fields = new ArrayList<>(List.of(
                FieldSpec.<U>text("Username", true, U::getUsername, U::setUsername),
                FieldSpec.<U>password("Password", U::setPasswordHash),
                FieldSpec.<U>text("Name", false, U::getName, U::setName),
                FieldSpec.<U>text("Surname", false, U::getSurname, U::setSurname),
                FieldSpec.<U>text("Email", false, U::getEmail, U::setEmail).check(contains("@")),
                FieldSpec.<U>text("Phone", false, U::getPhone, U::setPhone)
                        .check(matches("[+0-9 ()-]{5,20}", "must be a phone number such as +370 600 00000")),
                FieldSpec.<U>bool("Blocked", U::isBlocked, U::setBlocked)));
        fields.addAll(List.of(extra));
        return fields;
    }

    private CrudTab<PetOwner> petOwners() {
        return tab("Pet owners", PetOwner.class, PetOwner::new, EntityTabs.<PetOwner>userFields(
                date("Birth date", false, PetOwner::getBirthDate, PetOwner::setBirthDate).check(notInFuture()),
                entity("Address", false, "address", Address.class, PetOwner::getAddress, PetOwner::setAddress)
                        .cascaded()));
    }

    private CrudTab<Caretaker> caretakers() {
        return tab("Caretakers", Caretaker.class, () -> {
            Caretaker caretaker = new Caretaker();
            caretaker.setMaxConcurrentPets(1);
            return caretaker;
        }, EntityTabs.<Caretaker>userFields(
                date("Employment date", false, Caretaker::getEmploymentDate, Caretaker::setEmploymentDate),
                area("Bio", false, Caretaker::getBio, Caretaker::setBio),
                integer("Max concurrent pets", true, Caretaker::getMaxConcurrentPets, Caretaker::setMaxConcurrentPets)
                        .check(atLeast(1)),
                entity("Company", false, "company", Company.class, Caretaker::getCompany, Caretaker::setCompany)));
    }

    private CrudTab<CompanyManager> managers() {
        return tab("Company managers", CompanyManager.class, CompanyManager::new, EntityTabs.<CompanyManager>userFields(
                entity("Company", true, "company", Company.class, CompanyManager::getCompany, CompanyManager::setCompany)));
    }

    private CrudTab<Administrator> administrators() {
        return tab("Administrators", Administrator.class, Administrator::new, EntityTabs.<Administrator>userFields());
    }

    private CrudTab<Company> companies() {
        return tab("Companies", Company.class, Company::new, List.of(
                text("Name", true, Company::getName, Company::setName),
                text("Company code", false, Company::getCompanyCode, Company::setCompanyCode),
                text("Website", false, Company::getWebsite, Company::setWebsite),
                area("Description", false, Company::getDescription, Company::setDescription),
                entity("Address", false, "address", Address.class, Company::getAddress, Company::setAddress)
                        .cascaded()));
    }

    private CrudTab<Address> addresses() {
        return tab("Addresses", Address.class, Address::new, List.of(
                text("Street", true, Address::getStreet, Address::setStreet),
                text("City", true, Address::getCity, Address::setCity),
                text("Postal code", false, Address::getPostalCode, Address::setPostalCode),
                text("Country", false, Address::getCountry, Address::setCountry),
                decimal("Latitude", true, Address::getLatitude, Address::setLatitude).check(between(-90, 90)),
                decimal("Longitude", true, Address::getLongitude, Address::setLongitude).check(between(-180, 180))));
    }

    private CrudTab<Pet> pets() {
        return tab("Pets", Pet.class, Pet::new, List.of(
                text("Name", true, Pet::getName, Pet::setName),
                choice("Species", true, PetSpecies.class, Pet::getSpecies, Pet::setSpecies),
                choice("Size", true, PetSize.class, Pet::getSize, Pet::setSize),
                text("Breed", false, Pet::getBreed, Pet::setBreed),
                date("Birth date", false, Pet::getBirthDate, Pet::setBirthDate).check(notInFuture()),
                area("Notes", false, Pet::getNotes, Pet::setNotes),
                entity("Owner", true, "owner", PetOwner.class, Pet::getOwner, Pet::setOwner)));
    }

    private CrudTab<PetService> services() {
        Operations<PetService> standard = Operations.standard(db, PetService.class);
        Operations<PetService> operations = new Operations<>() {
            @Override
            public PetService create(PetService service) {
                return standard.create(service);
            }

            @Override
            public PetService update(PetService service) {
                return standard.update(service);
            }

            @Override
            public String delete(int id) {
                return db.deleteOrDeactivateService(id) == CustomHibernate.ServiceRemoval.DEACTIVATED
                        ? "The service has reservations, so it was marked inactive instead of being deleted." : null;
            }
        };
        return new CrudTab<>(db, PetService.class, "Services", PetService::new, List.of(
                text("Title", true, PetService::getTitle, PetService::setTitle),
                area("Description", false, PetService::getDescription, PetService::setDescription),
                choice("Service type", true, ServiceType.class, PetService::getServiceType, PetService::setServiceType),
                choice("Location", true, ServiceLocation.class, PetService::getLocation, PetService::setLocation),
                decimal("Price", true, PetService::getPrice, PetService::setPrice).check(atLeast(0)).range(),
                integer("Duration (min)", true, PetService::getDurationMinutes, PetService::setDurationMinutes)
                        .check(atLeast(1)),
                choices("Allowed species", PetSpecies.class, PetService::getAllowedSpecies, PetService::setAllowedSpecies),
                choices("Allowed sizes", PetSize.class, PetService::getAllowedSizes, PetService::setAllowedSizes),
                bool("Active", PetService::isActive, PetService::setActive),
                bool("Temporarily unavailable", PetService::isTemporarilyUnavailable,
                        PetService::setTemporarilyUnavailable),
                entity("Company", true, "company", Company.class, PetService::getCompany, PetService::setCompany),
                entities("Caretakers", Caretaker.class, PetService::getCaretakers, PetService::setCaretakers)),
                operations);
    }

    private CrudTab<WorkDay> workDays() {
        return tab("Work days", WorkDay.class, WorkDay::new, List.of(
                entity("Caretaker", true, "caretaker", Caretaker.class, WorkDay::getCaretaker, WorkDay::setCaretaker),
                choice("Day of week", true, DayOfWeek.class, WorkDay::getDayOfWeek, WorkDay::setDayOfWeek),
                time("Start time", true, WorkDay::getStartTime, WorkDay::setStartTime),
                time("End time", true, WorkDay::getEndTime, WorkDay::setEndTime).check(after("Start time"))));
    }

    private CrudTab<WorkBreak> workBreaks() {
        return tab("Breaks", WorkBreak.class, WorkBreak::new, List.of(
                entity("Work day", true, "workDay", WorkDay.class, WorkBreak::getWorkDay, WorkBreak::setWorkDay),
                time("Start time", true, WorkBreak::getStartTime, WorkBreak::setStartTime),
                time("End time", true, WorkBreak::getEndTime, WorkBreak::setEndTime).check(after("Start time"))));
    }

    private CrudTab<TimeOff> timeOffs() {
        return tab("Time off", TimeOff.class, TimeOff::new, List.of(
                entity("Caretaker", true, "caretaker", Caretaker.class, TimeOff::getCaretaker, TimeOff::setCaretaker),
                choice("Type", true, TimeOffType.class, TimeOff::getType, TimeOff::setType),
                date("Start date", true, TimeOff::getStartDate, TimeOff::setStartDate),
                date("End date", true, TimeOff::getEndDate, TimeOff::setEndDate).check(notBefore("Start date")),
                text("Reason", false, TimeOff::getReason, TimeOff::setReason)));
    }

    private CrudTab<Reservation> reservations() {
        Operations<Reservation> standard = Operations.standard(db, Reservation.class);
        Operations<Reservation> operations = new Operations<>() {
            @Override
            public Reservation create(Reservation reservation) {
                return db.createReservation(reservation);
            }

            @Override
            public Reservation update(Reservation reservation) {
                return db.updateReservation(reservation);
            }

            @Override
            public String delete(int id) {
                return standard.delete(id);
            }
        };
        return new CrudTab<>(db, Reservation.class, "Reservations", () -> {
            Reservation reservation = new Reservation();
            LocalDateTime now = LocalDateTime.now().withSecond(0).withNano(0);
            reservation.setStartTime(now);
            reservation.setEndTime(now.plusHours(1));
            return reservation;
        }, List.of(
                entity("Pet owner", true, "petOwner", PetOwner.class, Reservation::getPetOwner, Reservation::setPetOwner),
                entity("Pet", true, "pet", Pet.class, Reservation::getPet, Reservation::setPet)
                        .check((pet, all) -> pet instanceof Pet p && all.get("Pet owner") != null
                                && !Entities.sameRow(p.getOwner(), all.get("Pet owner"))
                                ? "does not belong to the chosen pet owner" : null),
                entity("Service", true, "service", PetService.class, Reservation::getService, Reservation::setService),
                entity("Caretaker", false, "caretaker", Caretaker.class, Reservation::getCaretaker,
                        Reservation::setCaretaker),
                dateTime("Start", true, Reservation::getStartTime, Reservation::setStartTime),
                dateTime("End", true, Reservation::getEndTime, Reservation::setEndTime).check(after("Start")),
                decimal("Price", true, Reservation::getPrice, Reservation::setPrice).check(atLeast(0)).range(),
                choice("Status", true, ReservationStatus.class, Reservation::getStatus, Reservation::setStatus),
                area("Comment", false, Reservation::getComment, Reservation::setComment),
                entity("Report", false, "report", ServiceReport.class, Reservation::getReport, Reservation::setReport)
                        .cascaded()),
                operations);
    }

    private CrudTab<StatusChange> statusChanges() {
        return tab("Status changes", StatusChange.class, () -> {
            StatusChange change = new StatusChange();
            change.setChangedAt(LocalDateTime.now().withSecond(0).withNano(0));
            return change;
        }, List.of(
                entity("Reservation", true, "reservation", Reservation.class, StatusChange::getReservation,
                        StatusChange::setReservation),
                choice("Old status", false, ReservationStatus.class, StatusChange::getOldStatus,
                        StatusChange::setOldStatus),
                choice("New status", true, ReservationStatus.class, StatusChange::getNewStatus,
                        StatusChange::setNewStatus),
                dateTime("Changed at", true, StatusChange::getChangedAt, StatusChange::setChangedAt)));
    }

    private CrudTab<Message> messages() {
        return tab("Messages", Message.class, Message::new, List.of(
                entity("Reservation", true, "reservation", Reservation.class, Message::getReservation,
                        Message::setReservation),
                entity("Sender", true, "sender", User.class, Message::getSender, Message::setSender),
                area("Text", true, Message::getText, Message::setText),
                dateTime("Sent at", false, Message::getSentAt, Message::setSentAt),
                dateTime("Read at", false, Message::getReadAt, Message::setReadAt).check(notBefore("Sent at")),
                bool("Edited", Message::isEdited, Message::setEdited)));
    }

    private CrudTab<ServiceReport> reports() {
        return tab("Service reports", ServiceReport.class, ServiceReport::new, List.of(
                dateTime("Actual start", false, ServiceReport::getActualStart, ServiceReport::setActualStart),
                dateTime("Actual end", false, ServiceReport::getActualEnd, ServiceReport::setActualEnd)
                        .check(after("Actual start")),
                area("Actions done", false, ServiceReport::getActionsDescription, ServiceReport::setActionsDescription),
                bool("Fed", ServiceReport::isWasFed, ServiceReport::setWasFed),
                decimal("Distance walked (km)", true, ServiceReport::getDistanceWalkedKm,
                        ServiceReport::setDistanceWalkedKm).check(atLeast(0))));
    }

    private CrudTab<ReportPhoto> photos() {
        return tab("Photos", ReportPhoto.class, ReportPhoto::new, List.of(
                entity("Report", true, "report", ServiceReport.class, ReportPhoto::getReport, ReportPhoto::setReport),
                file("File", true, ReportPhoto::getFilePath, ReportPhoto::setFilePath),
                dateTime("Uploaded at", false, ReportPhoto::getUploadedAt, ReportPhoto::setUploadedAt)));
    }

    private CrudTab<Incident> incidents() {
        return tab("Incidents", Incident.class, Incident::new, List.of(
                entity("Report", true, "report", ServiceReport.class, Incident::getReport, Incident::setReport),
                area("Description", true, Incident::getDescription, Incident::setDescription),
                choice("Status", true, IncidentStatus.class, Incident::getStatus, Incident::setStatus)));
    }

    private CrudTab<Review> reviews() {
        Operations<Review> standard = Operations.standard(db, Review.class);
        Operations<Review> operations = new Operations<>() {
            @Override
            public Review create(Review review) {
                return db.createReview(review);
            }

            @Override
            public Review update(Review review) {
                return standard.update(review);
            }

            @Override
            public String delete(int id) {
                return standard.delete(id);
            }
        };
        return new CrudTab<>(db, Review.class, "Reviews", Review::new, List.of(
                entity("Reservation", true, "reservation", Reservation.class, Review::getReservation,
                        Review::setReservation),
                entity("Author", true, "author", User.class, Review::getAuthor, Review::setAuthor),
                entity("Reviewed user", false, "reviewedUser", User.class, Review::getReviewedUser,
                        Review::setReviewedUser),
                entity("Reviewed company", false, "reviewedCompany", Company.class, Review::getReviewedCompany,
                        Review::setReviewedCompany).check(oneOf("Reviewed user")),
                integer("Rating (1-5)", true, Review::getRating, Review::setRating).check(between(1, 5)),
                integer("Pet behavior (1-5)", false, Review::getPetBehaviorRating, Review::setPetBehaviorRating)
                        .check(between(1, 5)),
                area("Comment", false, Review::getComment, Review::setComment),
                bool("Active", Review::isActive, Review::setActive)),
                operations);
    }

    private CrudTab<Comment> comments() {
        return tab("Comments", Comment.class, Comment::new, List.of(
                entity("Author", true, "author", User.class, Comment::getAuthor, Comment::setAuthor),
                area("Text", true, Comment::getText, Comment::setText),
                entity("Company", false, "company", Company.class, Comment::getCompany, Comment::setCompany)
                        .check(oneOf("Caretaker", "Parent comment")),
                entity("Caretaker", false, "caretaker", Caretaker.class, Comment::getCaretaker, Comment::setCaretaker),
                entity("Parent comment", false, "parent", Comment.class, Comment::getParent, Comment::setParent)
                        .check((parent, all) -> parent != null && all.entity() != null
                                && Entities.sameRow(parent, all.entity()) ? "cannot be the comment itself" : null)));
    }
}
