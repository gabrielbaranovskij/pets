package coursework.courseworkprif.ui;

import coursework.courseworkprif.HelloApplication;
import coursework.courseworkprif.fxcontrollers.LoginForm;
import coursework.courseworkprif.fxcontrollers.MainForm;
import coursework.courseworkprif.hibernate.CustomHibernate;
import coursework.courseworkprif.hibernate.DatabaseConnection;
import coursework.courseworkprif.model.*;
import coursework.courseworkprif.utils.PasswordUtils;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;
import javafx.application.Platform;
import javafx.embed.swing.SwingFXUtils;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.TabPane;
import javafx.scene.image.WritableImage;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;

import javax.imageio.ImageIO;
import java.io.File;
import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class UiSmokeTest {

    private static EntityManagerFactory emf;
    private static CustomHibernate db;
    private static DatabaseConnection connection;
    private static Map<String, List<CrudTab<?>>> groups;
    private static final AtomicInteger seq = new AtomicInteger();

    private static Administrator admin;
    private static CompanyManager manager;
    private static Caretaker caretaker;
    private static PetOwner owner;
    private static Company company;
    private static PetService service;
    private static Reservation reservation;

    @BeforeAll
    static void start() throws Exception {
        boolean toolkit;
        try {
            Platform.startup(() -> {
            });
            toolkit = true;
        } catch (IllegalStateException alreadyRunning) {
            toolkit = true;
        } catch (Throwable noDisplay) {
            toolkit = false;
        }
        Assumptions.assumeTrue(toolkit, "JavaFX toolkit not available (no display)");
        Platform.setImplicitExit(false);
        connection = new DatabaseConnection(() -> Persistence.createEntityManagerFactory("PetCareTest"));
        connection.connect();
        emf = connection.emf();
        db = connection.db();
        HelloApplication.connection = connection;
        seed();
        groups = fx(() -> EntityTabs.allGroups(db));
    }

    @AfterAll
    static void stop() {
        if (connection != null) {
            connection.disconnect();
        }
    }

    // ---------------------------------------------------------------- tests

    @Test
    @Order(1)
    void oneTabPerEntityAndEveryTableLoads() throws Exception {
        Set<Class<?>> entities = emf.getMetamodel().getEntities().stream()
                .map(e -> e.getJavaType()).filter(t -> t != User.class).collect(Collectors.toSet());
        Set<Class<?>> tabbed = allTabs().stream().map(CrudTab::entityType).collect(Collectors.toSet());
        assertEquals(entities, tabbed);
        assertEquals(allTabs().size(), tabbed.size(), "no entity has two tabs");
        assertEquals(List.of("Users", "Companies", "Pets", "Services", "Schedule", "Reservations", "Reports",
                "Feedback"), new ArrayList<>(groups.keySet()));

        fx(() -> {
            for (CrudTab<?> tab : allTabs()) {
                loadAndDisplayEverything(tab);
                assertFalse(tab.table().getItems().isEmpty(), tab.getText() + " has seeded rows");
            }
            return null;
        });
    }

    private static <T> void loadAndDisplayEverything(CrudTab<T> tab) {
        tab.load();
        for (T row : tab.table().getItems()) {
            tab.specs().forEach(spec -> spec.display(row));
        }
    }

    @Test
    @Order(2)
    void everyDialogBuildsForNewAndExistingRows() throws Exception {
        fx(() -> {
            for (CrudTab<?> tab : allTabs()) {
                buildDialogs(tab);
            }
            return null;
        });
    }

    private static <T> void buildDialogs(CrudTab<T> tab) {
        assertNotNull(tab.dialogFor(tab.newEntity(), true).scene());
        tab.load();
        for (T row : tab.table().getItems()) {
            assertNotNull(tab.dialogFor(row, false).scene());
        }
    }

    @Test
    @Order(3)
    void roleRuleLimitsManagerGroups() throws Exception {
        List<String> adminGroups = outerTitles(fx(() -> EntityTabs.build(db, admin).pane()));
        List<String> managerGroups = outerTitles(fx(() -> EntityTabs.build(db, manager).pane()));
        assertEquals(8, adminGroups.size());
        assertEquals(List.of("Services", "Schedule", "Reservations", "Reports", "Feedback"), managerGroups);
    }

    private static List<String> outerTitles(TabPane pane) {
        return pane.getTabs().stream().map(t -> t.getText()).toList();
    }

    @Test
    @Order(4)
    void validationRejectsBadInput() throws Exception {
        FormModel<PetService> services = model(PetService.class);
        PetService draft = new PetService();
        String problems = services.save(draft, true, raw(
                "Title", "", "Price", "-5", "Duration (min)", "0", "Company", null, "Service type", null));
        assertTrue(problems.contains("Title: is required"), problems);
        assertTrue(problems.contains("Price: must be at least 0"), problems);
        assertTrue(problems.contains("Duration (min): must be at least 1"), problems);
        assertTrue(problems.contains("Company: is required"), problems);
        assertTrue(problems.contains("Service type: is required"), problems);
        assertNull(draft.getTitle(), "entity untouched while invalid");
        assertTrue(services.save(new PetService(), true, raw("Price", "abc")).contains("Price: must be a number"));

        FormModel<Review> reviews = model(Review.class);
        String rating = reviews.save(new Review(), true, raw("Rating (1-5)", "7", "Pet behavior (1-5)", "0"));
        assertTrue(rating.contains("Rating (1-5): must be between 1 and 5"), rating);
        assertTrue(rating.contains("Pet behavior (1-5): must be between 1 and 5"), rating);
        assertTrue(reviews.save(new Review(), true, raw("Rating (1-5)", "x")).contains("must be a whole number"));

        FormModel<WorkDay> days = model(WorkDay.class);
        String time = days.save(new WorkDay(), true, raw("Start time", "9:00", "End time", "25:99"));
        assertTrue(time.contains("Start time: must be a time as HH:mm"), time);
        assertTrue(time.contains("End time: must be a time as HH:mm"), time);
        String order = days.save(new WorkDay(), true, raw("Start time", "17:00", "End time", "09:00"));
        assertTrue(order.contains("End time: must be after Start time"), order);

        FormModel<Reservation> reservations = model(Reservation.class);
        String dates = reservations.save(new Reservation(), true,
                raw("Start", "2030-01-01", "End", "2030-01-01 09:00"));
        assertTrue(dates.contains("Start: must be both a date and a time as HH:mm"), dates);
        String backwards = reservations.save(new Reservation(), true,
                raw("Start", "2030-01-02 10:00", "End", "2030-01-01 09:00"));
        assertTrue(backwards.contains("End: must be after Start"), backwards);

        FormModel<TimeOff> off = model(TimeOff.class);
        assertTrue(off.save(new TimeOff(), true, raw("Start date", "2030-02-10", "End date", "2030-02-01"))
                .contains("End date: must not be before Start date"));
        assertTrue(off.save(new TimeOff(), true, raw("Start date", "10.02.2030")).contains("a date as yyyy-MM-dd"));

        FormModel<Administrator> admins = model(Administrator.class);
        String user = admins.save(new Administrator(), true, raw("Username", "  ", "Password", "abc",
                "Email", "nobody", "Phone", "call me"));
        assertTrue(user.contains("Username: is required"), user);
        assertTrue(user.contains("Password: must have at least 4 characters"), user);
        assertTrue(user.contains("Email: must contain @"), user);
        assertTrue(user.contains("Phone: must be a phone number"), user);
        assertTrue(admins.save(new Administrator(), true, raw("Username", "u")).contains("Password: is required"));

        FormModel<Address> addresses = model(Address.class);
        assertTrue(addresses.save(new Address(), true, raw("Street", "s", "City", "c", "Latitude", "95",
                "Longitude", "-200")).contains("Latitude: must be between -90 and 90"));

        FormModel<Comment> comments = model(Comment.class);
        String orphan = comments.save(new Comment(), true, raw("Text", "hi", "Author", owner));
        assertTrue(orphan.contains("Company: fill this or one of"), orphan);

        FormModel<Pet> pets = model(Pet.class);
        assertTrue(pets.save(new Pet(), true, raw("Name", "x".repeat(300))).contains("Name: is too long"));
        assertTrue(pets.save(new Pet(), true, raw("Name", "Rex", "Species", PetSpecies.DOG, "Size", PetSize.SMALL,
                "Owner", owner, "Birth date", "2999-01-01")).contains("Birth date: cannot be in the future"));
    }

    @Test
    @Order(5)
    void duplicateUsernameShowsDatabaseError() {
        FormModel<Administrator> admins = model(Administrator.class);
        String first = uniq("dupe");
        assertNull(admins.save(new Administrator(), true, raw("Username", first, "Password", "secret")));
        String second = admins.save(new Administrator(), true, raw("Username", first, "Password", "secret"));
        assertNotNull(second);
        assertTrue(second.startsWith("create Administrator failed"), second);
        assertTrue(second.toLowerCase().contains("unique"), second);
    }

    @Test
    @Order(6)
    void createEditDeleteThroughTheGenericForm() throws Exception {
        // PetOwner linked to an existing Address (cascaded link), BCrypt password
        Address address = db.create(address());
        FormModel<PetOwner> owners = model(PetOwner.class);
        String ownerName = uniq("formowner");
        assertNull(owners.save(new PetOwner(), true, raw("Username", ownerName, "Password", "secret1",
                "Name", "Ann", "Email", "ann@example.com", "Phone", "+370 600 00000", "Birth date", "1990-05-01",
                "Address", address)));
        PetOwner created = rowWhere(PetOwner.class, o -> o.getUsername().equals(ownerName));
        assertEquals(address.getId(), created.getAddress().getId());
        assertTrue(PasswordUtils.verify("secret1", created.getPasswordHash()));
        assertNotEquals("secret1", created.getPasswordHash());

        // edit: empty password keeps the hash, a new one replaces it
        String oldHash = created.getPasswordHash();
        assertNull(owners.save(created, false, with(rawFrom(owners, created), "Name", "Anna")));
        PetOwner edited = rowWhere(PetOwner.class, o -> o.getUsername().equals(ownerName));
        assertEquals("Anna", edited.getName());
        assertEquals(oldHash, edited.getPasswordHash());
        assertNull(owners.save(edited, false, with(rawFrom(owners, edited), "Password", "another")));
        assertTrue(PasswordUtils.verify("another", rowWhere(PetOwner.class, o -> o.getUsername().equals(ownerName))
                .getPasswordHash()));

        // Pet (part of owner) via the Owner combo
        FormModel<Pet> pets = model(Pet.class);
        assertNull(pets.save(new Pet(), true, raw("Name", "Bella", "Species", PetSpecies.CAT, "Size", PetSize.SMALL,
                "Owner", edited)));
        Pet pet = rowWhere(Pet.class, p -> p.getName().equals("Bella"));
        assertEquals(edited.getId(), pet.getOwner().getId());
        assertNull(pets.save(pet, false, with(rawFrom(pets, pet), "Name", "Bella2")));
        assertNotNull(rowWhere(Pet.class, p -> p.getName().equals("Bella2")));

        // PetService with enum sets and caretaker list (EAGER collections survive detaching)
        FormModel<PetService> services = model(PetService.class);
        String title = uniq("Walk");
        assertNull(services.save(new PetService(), true, raw("Title", title, "Service type", ServiceType.WALKING,
                "Location", ServiceLocation.OUTDOORS, "Price", "12,5", "Duration (min)", "45",
                "Allowed species", new HashSet<>(Set.of(PetSpecies.DOG, PetSpecies.CAT)),
                "Allowed sizes", new HashSet<>(Set.of(PetSize.SMALL)), "Active", true, "Company", company,
                "Caretakers", new ArrayList<>(List.of(caretaker)))));
        PetService stored = rowWhere(PetService.class, s -> title.equals(s.getTitle()));
        assertEquals(12.5, stored.getPrice());
        assertEquals(Set.of(PetSpecies.DOG, PetSpecies.CAT), stored.getAllowedSpecies());
        assertEquals(Set.of(PetSize.SMALL), stored.getAllowedSizes());
        assertEquals(1, stored.getCaretakers().size());
        assertNull(services.save(stored, false, with(rawFrom(services, stored), "Price", "20")));
        assertEquals(20.0, db.findById(PetService.class, stored.getId()).getPrice());

        // WorkDay
        FormModel<WorkDay> days = model(WorkDay.class);
        assertNull(days.save(new WorkDay(), true, raw("Caretaker", caretaker, "Day of week", DayOfWeek.TUESDAY,
                "Start time", "09:00", "End time", "17:30")));
        WorkDay day = rowWhere(WorkDay.class, d -> d.getDayOfWeek() == DayOfWeek.TUESDAY);
        assertEquals(java.time.LocalTime.of(17, 30), day.getEndTime());

        // ReportPhoto: create, edit, delete
        FormModel<ReportPhoto> photos = model(ReportPhoto.class);
        ServiceReport report = rowWhere(ServiceReport.class, r -> r.getId() == reservation.getReport().getId());
        assertNull(photos.save(new ReportPhoto(), true, raw("Report", report, "File", "C:\\photos\\dog.png")));
        ReportPhoto photo = rowWhere(ReportPhoto.class, p -> "C:\\photos\\dog.png".equals(p.getFilePath()));
        assertNotNull(photo.getUploadedAt());
        assertNull(photos.save(photo, false, with(rawFrom(photos, photo), "File", "D:\\cat.png")));
        assertEquals("D:\\cat.png", db.findById(ReportPhoto.class, photo.getId()).getFilePath());
        assertNull(tab(ReportPhoto.class).operations().delete(photo.getId()));
        assertNull(db.findById(ReportPhoto.class, photo.getId()));

        // Reservation: create with an existing report (cascaded link), status change on edit
        ServiceReport freeReport = db.create(new ServiceReport());
        FormModel<Reservation> reservations = model(Reservation.class);
        PetOwner seededOwner = rowWhere(PetOwner.class, o -> o.getId() == owner.getId());
        Pet seededPet = rowWhere(Pet.class, p -> p.getOwner().getId() == owner.getId());
        assertNull(reservations.save(new Reservation(), true, raw("Pet owner", seededOwner, "Pet", seededPet,
                "Service", stored, "Caretaker", caretaker, "Start", "2030-01-01 10:00", "End", "2030-01-01 11:00",
                "Price", "20", "Status", ReservationStatus.PENDING, "Report", freeReport)));
        Reservation madeRes = rowWhere(Reservation.class, r -> r.getReport() != null
                && r.getReport().getId() == freeReport.getId());
        assertNull(reservations.save(madeRes, false, with(rawFrom(reservations, madeRes),
                "Status", ReservationStatus.CONFIRMED)));
        assertEquals(ReservationStatus.CONFIRMED, db.findById(Reservation.class, madeRes.getId()).getStatus());
        List<StatusChange> changes = db.findWhere(StatusChange.class, "e.reservation.id = :r",
                Map.of("r", madeRes.getId()));
        assertEquals(1, changes.size());
        assertEquals(ReservationStatus.PENDING, changes.get(0).getOldStatus());

        // the wrong pet for the owner is rejected
        Pet otherPet = rowWhere(Pet.class, p -> p.getName().equals("Bella2"));
        String mismatch = reservations.save(new Reservation(), true, raw("Pet owner", seededOwner, "Pet", otherPet,
                "Service", stored, "Start", "2030-01-01 10:00", "End", "2030-01-01 11:00", "Price", "1",
                "Status", ReservationStatus.PENDING));
        assertTrue(mismatch.contains("does not belong to the chosen pet owner"), mismatch);

        // Review rules come back as text, not exceptions
        FormModel<Review> reviews = model(Review.class);
        Reservation done = rowWhere(Reservation.class, r -> r.getId() == reservation.getId());
        String twice = reviews.save(new Review(), true, raw("Reservation", done, "Author", seededOwner,
                "Reviewed user", caretaker, "Rating (1-5)", "5"));
        assertTrue(twice.contains("already reviewed"), twice);
        assertNull(reviews.save(new Review(), true, raw("Reservation", done, "Author", caretaker,
                "Reviewed user", seededOwner, "Rating (1-5)", "4", "Active", true)));

        // delete: a service with reservations is deactivated, an unused one is removed
        String note = tab(PetService.class).operations().delete(stored.getId());
        assertNotNull(note);
        assertFalse(db.findById(PetService.class, stored.getId()).isActive());
        PetService unused = db.create(newService(uniq("unused")));
        assertNull(tab(PetService.class).operations().delete(unused.getId()));
        assertNull(db.findById(PetService.class, unused.getId()));

        // delete a Pet (part) and see the owner remain
        assertNull(tab(Pet.class).operations().delete(otherPet.getId()));
        assertNull(db.findById(Pet.class, otherPet.getId()));
        assertNotNull(db.findById(PetOwner.class, edited.getId()));
    }

    @Test
    @Order(7)
    void loginRules() {
        assertEquals(admin.getId(), LoginForm.authenticate(db, admin.getUsername(), "secret").getId());
        assertEquals(manager.getId(), LoginForm.authenticate(db, manager.getUsername(), "secret").getId());
        assertTrue(assertThrows(IllegalStateException.class,
                () -> LoginForm.authenticate(db, "nobody-here", "x")).getMessage().contains("Unknown user"));
        assertTrue(assertThrows(IllegalStateException.class,
                () -> LoginForm.authenticate(db, admin.getUsername(), "wrong")).getMessage().contains("Wrong password"));
        Administrator blocked = user(new Administrator(), "blocked");
        blocked.setBlocked(true);
        db.create(blocked);
        assertTrue(assertThrows(IllegalStateException.class,
                () -> LoginForm.authenticate(db, blocked.getUsername(), "secret")).getMessage().contains("blocked"));
        assertTrue(assertThrows(IllegalStateException.class,
                () -> LoginForm.authenticate(db, owner.getUsername(), "secret")).getMessage()
                .contains("Only administrators and company managers"));
        assertTrue(assertThrows(IllegalStateException.class, () -> LoginForm.authenticate(db, " ", "x"))
                .getMessage().contains("username"));
    }

    @Test
    @Order(8)
    void seedingCreatesAdminOnlyOnEmptyUsersTable() {
        assertFalse(db.findAll(User.class).isEmpty());
        int before = db.findAll(User.class).size();
        HelloApplication.seedAdminIfEmpty(db);
        assertEquals(before, db.findAll(User.class).size());
    }

    @Test
    @Order(12)
    void snapshots() throws Exception {
        File dir = new File("target/screens");
        assertTrue(dir.isDirectory() || dir.mkdirs());
        WritableImage main = fx(() -> {
            FXMLLoader loader = new FXMLLoader(HelloApplication.class.getResource("main-form.fxml"));
            Parent root = loader.load();
            MainForm controller = loader.getController();
            controller.start(admin, connection, null);
            TabPane outer = (TabPane) controller.content.getChildren().get(0);
            outer.getSelectionModel().select(3);
            Scene scene = Ui.styled(new Scene(root, 1200, 750));
            return scene.snapshot(null);
        });
        write(main, new File(dir, "main.png"));

        WritableImage dialog = fx(() -> {
            CrudTab<PetService> tab = tab(PetService.class);
            tab.load();
            PetService row = tab.table().getItems().get(0);
            return tab.dialogFor(row, false).scene().snapshot(null);
        });
        write(dialog, new File(dir, "dialog.png"));

        WritableImage filter = fx(() -> {
            FXMLLoader loader = new FXMLLoader(HelloApplication.class.getResource("main-form.fxml"));
            Parent root = loader.load();
            MainForm controller = loader.getController();
            controller.start(admin, connection, null);
            TabPane outer = (TabPane) controller.content.getChildren().get(0);
            outer.getSelectionModel().select(3);
            @SuppressWarnings("unchecked")
            CrudTab<PetService> services = (CrudTab<PetService>) ((TabPane) outer.getTabs().get(3).getContent())
                    .getTabs().get(0);
            services.setSearchText("");
            services.choose("Active", true);
            services.setRange("Price", "5", "40");
            services.load();
            assertFalse(services.table().getItems().isEmpty());
            return Ui.styled(new Scene(root, 1200, 750)).snapshot(null);
        });
        write(filter, new File(dir, "filter.png"));
        assertTrue(new File(dir, "main.png").length() > 10_000);
        assertTrue(new File(dir, "dialog.png").length() > 5_000);
    }

    @Test
    @Order(10)
    void filteredReadsRunInTheDatabase() throws Exception {
        String tag = uniq("flt");
        Company other = new Company();
        other.setName(tag + "Other");
        other = db.create(other);
        db.create(service(tag + "A", ServiceType.WALKING, 10, company, true));
        db.create(service(tag + "B", ServiceType.GROOMING, 30, other, true));
        db.create(service(tag + "C", ServiceType.WALKING, 50, other, false));
        for (String name : List.of("Zorro", "Zorra", "Milo")) {
            Pet pet = new Pet();
            pet.setName(name + tag);
            pet.setSpecies(PetSpecies.DOG);
            pet.setSize(PetSize.SMALL);
            pet.setOwner(owner);
            db.create(pet);
        }
        CrudTab<PetService> services = tab(PetService.class);
        CrudTab<Pet> pets = tab(Pet.class);
        CrudTab<Reservation> reservations = tab(Reservation.class);
        Company otherCompany = other;

        // text search, case-insensitive, one query
        assertEquals(Set.of(tag + "A", tag + "B", tag + "C"), titles(services, tag.toUpperCase(), t -> { }));
        assertEquals(Set.of("Zorro" + tag, "Zorra" + tag), names(pets, "zorr", t -> { }));
        assertEquals(Set.of(), names(pets, "%", t -> { }), "LIKE wildcards are escaped");
        assertEquals(Set.of(), names(pets, "' or 1=1 --", t -> { }), "input is bound, not concatenated");

        // enum, boolean, entity and range filters, alone and combined
        assertEquals(Set.of(tag + "A", tag + "C"),
                titles(services, tag, t -> t.choose("Service type", ServiceType.WALKING)));
        assertEquals(Set.of(tag + "A", tag + "B"), titles(services, tag, t -> t.choose("Active", true)));
        assertEquals(Set.of(tag + "C"), titles(services, tag, t -> t.choose("Active", false)));
        assertEquals(Set.of(tag + "B", tag + "C"), titles(services, tag, t -> t.choose("Company", otherCompany)));
        assertEquals(Set.of(tag + "B"), titles(services, tag, t -> t.setRange("Price", "20", "40")));
        assertEquals(Set.of(tag + "B", tag + "C"), titles(services, tag, t -> t.setRange("Price", "20", "")));
        assertEquals(Set.of(tag + "A", tag + "B"), titles(services, tag, t -> t.setRange("Price", "", "30")));
        assertEquals(Set.of(tag + "A"), titles(services, tag, t -> {
            t.choose("Service type", ServiceType.WALKING);
            t.choose("Active", true);
            t.setRange("Price", "", "20");
        }));
        assertEquals(Set.of(), titles(services, tag, t -> {
            t.choose("Service type", ServiceType.GROOMING);
            t.choose("Company", company);
        }));
        IllegalArgumentException bad = assertThrows(IllegalArgumentException.class,
                () -> titles(services, tag, t -> t.setRange("Price", "abc", "")));
        assertTrue(bad.getMessage().contains("Price (min): must be a number"), bad.getMessage());

        // entity filter on Reservation by pet, enum filter by status
        Pet rex = rowWhere(Pet.class, p -> p.getId() == reservation.getPet().getId());
        Pet bystander = rowWhere(Pet.class, p -> p.getName().equals("Milo" + tag));
        List<Reservation> ofRex = fx(() -> filtered(reservations, "", t -> t.choose("Pet", rex)));
        assertFalse(ofRex.isEmpty());
        assertTrue(ofRex.stream().allMatch(r -> r.getPet().getId() == rex.getId()));
        assertTrue(fx(() -> filtered(reservations, "", t -> t.choose("Pet", bystander))).isEmpty());
        List<Reservation> completed = fx(() -> filtered(reservations, "",
                t -> t.choose("Status", ReservationStatus.COMPLETED)));
        assertTrue(completed.stream().allMatch(r -> r.getStatus() == ReservationStatus.COMPLETED));
        assertTrue(completed.stream().anyMatch(r -> r.getId() == reservation.getId()));

        // full read still returns everything
        int all = db.findAll(PetService.class).size();
        assertEquals(all, fx(() -> filtered(services, "", t -> { })).size());
        assertTrue(all >= 3);
    }

    @Test
    @Order(11)
    void everyTabFilterQueryIsValid() throws Exception {
        fx(() -> {
            for (CrudTab<?> tab : allTabs()) {
                exerciseFilters(tab);
            }
            return null;
        });
    }

    private static <T> void exerciseFilters(CrudTab<T> tab) {
        tab.clearFilters();
        tab.setSearchText("a");
        tab.load();
        tab.clearFilters();
        tab.load();
        List<T> all = new ArrayList<>(tab.table().getItems());
        for (FieldSpec<T> spec : tab.specs()) {
            Object value = switch (spec.kind) {
                case ENUM -> spec.type.getEnumConstants()[0];
                case BOOL -> Boolean.TRUE;
                case ENTITY -> all.stream().map(spec.getter).filter(java.util.Objects::nonNull).findFirst()
                        .orElse(null);
                default -> null;
            };
            if (value != null) {
                tab.choose(spec.label, value);
                tab.load();
                assertTrue(tab.table().getItems().size() <= all.size());
                tab.choose(spec.label, null);
            }
        }
    }

    private static <T> List<T> filtered(CrudTab<T> tab, String search, java.util.function.Consumer<CrudTab<T>> setup) {
        tab.clearFilters();
        tab.load();
        tab.setSearchText(search);
        setup.accept(tab);
        tab.load();
        return new ArrayList<>(tab.table().getItems());
    }

    private static Set<String> titles(CrudTab<PetService> tab, String search,
                                      java.util.function.Consumer<CrudTab<PetService>> setup) throws Exception {
        return fx(() -> filtered(tab, search, setup).stream().map(PetService::getTitle).collect(Collectors.toSet()));
    }

    private static Set<String> names(CrudTab<Pet> tab, String search, java.util.function.Consumer<CrudTab<Pet>> setup)
            throws Exception {
        return fx(() -> filtered(tab, search, setup).stream().map(Pet::getName).collect(Collectors.toSet()));
    }

    private static PetService service(String title, ServiceType type, double price, Company owner, boolean active) {
        PetService service = newService(title);
        service.setServiceType(type);
        service.setPrice(price);
        service.setCompany(owner);
        service.setActive(active);
        return service;
    }

    // ---------------------------------------------------------------- helpers

    private static void write(WritableImage image, File file) throws Exception {
        assertTrue(ImageIO.write(SwingFXUtils.fromFXImage(image, null), "png", file));
    }

    private static <R> R fx(Callable<R> job) throws Exception {
        if (Platform.isFxApplicationThread()) {
            return job.call();
        }
        CompletableFuture<R> result = new CompletableFuture<>();
        Platform.runLater(() -> {
            try {
                result.complete(job.call());
            } catch (Throwable t) {
                result.completeExceptionally(t);
            }
        });
        try {
            return result.get(60, TimeUnit.SECONDS);
        } catch (ExecutionException e) {
            if (e.getCause() instanceof Exception cause) {
                throw cause;
            }
            throw e;
        }
    }

    private static List<CrudTab<?>> allTabs() {
        return groups.values().stream().flatMap(List::stream).toList();
    }

    @SuppressWarnings("unchecked")
    private static <T> CrudTab<T> tab(Class<T> type) {
        return (CrudTab<T>) allTabs().stream().filter(t -> t.entityType() == type).findFirst().orElseThrow();
    }

    private static <T> FormModel<T> model(Class<T> type) {
        return tab(type).model();
    }

    private static <T> T rowWhere(Class<T> type, Predicate<T> filter) throws Exception {
        CrudTab<T> tab = tab(type);
        List<T> rows = fx(() -> {
            tab.clearFilters();
            tab.load();
            return new ArrayList<>(tab.table().getItems());
        });
        return rows.stream().filter(filter).findFirst().orElseThrow(
                () -> new AssertionError("no " + type.getSimpleName() + " row matches"));
    }

    private static Map<String, Object> raw(Object... keyValues) {
        Map<String, Object> map = new HashMap<>();
        for (int i = 0; i < keyValues.length; i += 2) {
            map.put((String) keyValues[i], keyValues[i + 1]);
        }
        return map;
    }

    private static Map<String, Object> with(Map<String, Object> base, Object... keyValues) {
        base.putAll(raw(keyValues));
        return base;
    }

    /** What the dialog would hand over for an untouched edit form. */
    private static <T> Map<String, Object> rawFrom(FormModel<T> model, T entity) {
        Map<String, Object> raw = new LinkedHashMap<>();
        for (FieldSpec<T> spec : model.specs) {
            Object value = spec.getter.apply(entity);
            raw.put(spec.label, switch (spec.kind) {
                case PASSWORD -> "";
                case BOOL, ENUM, ENUM_SET, ENTITY, ENTITY_LIST -> value;
                case DATE_TIME -> value == null ? "" : ((LocalDateTime) value).format(FormModel.DATE_TIME);
                case TIME -> value == null ? "" : ((java.time.LocalTime) value).format(FormModel.TIME);
                default -> value == null ? "" : value.toString();
            });
        }
        return raw;
    }

    private static String uniq(String prefix) {
        return prefix + seq.incrementAndGet();
    }

    private static <U extends User> U user(U user, String prefix) {
        user.setUsername(uniq(prefix));
        user.setName("Name");
        user.setPasswordHash(PasswordUtils.hash("secret"));
        return user;
    }

    private static Address address() {
        Address address = new Address();
        address.setStreet("Main 1");
        address.setCity("Kaunas");
        return address;
    }

    private static PetService newService(String title) {
        PetService service = new PetService();
        service.setTitle(title);
        service.setServiceType(ServiceType.GROOMING);
        service.setLocation(ServiceLocation.AT_PROVIDER);
        service.setPrice(10);
        service.setDurationMinutes(30);
        service.setCompany(company);
        return service;
    }

    private static void seed() {
        admin = db.create(user(new Administrator(), "admin"));
        company = new Company();
        company.setName(uniq("Company"));
        company.setAddress(address());
        company = db.create(company);
        manager = user(new CompanyManager(), "mgr");
        manager.setCompany(company);
        manager = db.create(manager);
        caretaker = user(new Caretaker(), "care");
        caretaker.setCompany(company);
        caretaker.setMaxConcurrentPets(2);
        caretaker = db.create(caretaker);

        owner = user(new PetOwner(), "owner");
        owner.setAddress(address());
        Pet rex = new Pet();
        rex.setName("Rex");
        rex.setSpecies(PetSpecies.DOG);
        rex.setSize(PetSize.MEDIUM);
        owner.addPet(rex);
        owner = db.create(owner);

        service = newService(uniq("svc"));
        service.getAllowedSpecies().add(PetSpecies.DOG);
        service.getCaretakers().add(caretaker);
        service = db.create(service);

        Reservation draft = new Reservation();
        draft.setPetOwner(owner);
        draft.setPet(owner.getPets().get(0));
        draft.setService(service);
        draft.setCaretaker(caretaker);
        draft.setStartTime(LocalDateTime.now());
        draft.setEndTime(LocalDateTime.now().plusHours(1));
        draft.setPrice(10);
        reservation = db.createReservation(draft);
        reservation.setStatus(ReservationStatus.COMPLETED);
        reservation = db.updateReservation(reservation);
        assertEquals(1, db.findAll(StatusChange.class).size());

        ServiceReport report = new ServiceReport();
        report.setActionsDescription("Walked");
        ReportPhoto photo = new ReportPhoto();
        photo.setFilePath("a.png");
        report.addPhoto(photo);
        Incident incident = new Incident();
        incident.setDescription("Barked");
        report.addIncident(incident);
        reservation.setReport(report);
        reservation = db.update(reservation);

        Message message = new Message();
        message.setText("Hello");
        message.setReservation(reservation);
        message.setSender(owner);
        db.create(message);

        Review review = new Review();
        review.setReservation(reservation);
        review.setAuthor(owner);
        review.setReviewedUser(caretaker);
        review.setRating(5);
        db.createReview(review);

        Comment comment = new Comment();
        comment.setAuthor(owner);
        comment.setCompany(company);
        comment.setText("Great place");
        db.create(comment);

        WorkDay day = new WorkDay();
        day.setCaretaker(caretaker);
        day.setDayOfWeek(DayOfWeek.MONDAY);
        day.setStartTime(java.time.LocalTime.of(9, 0));
        day.setEndTime(java.time.LocalTime.of(17, 0));
        day = db.create(day);
        WorkBreak lunch = new WorkBreak();
        lunch.setWorkDay(day);
        lunch.setStartTime(java.time.LocalTime.of(12, 0));
        lunch.setEndTime(java.time.LocalTime.of(13, 0));
        db.create(lunch);

        TimeOff off = new TimeOff();
        off.setCaretaker(caretaker);
        off.setType(TimeOffType.VACATION);
        off.setStartDate(java.time.LocalDate.now());
        off.setEndDate(java.time.LocalDate.now().plusDays(3));
        db.create(off);
    }
}
