package coursework.courseworkprif.hibernate;

import coursework.courseworkprif.hibernate.CustomHibernate.ServiceRemoval;
import coursework.courseworkprif.model.*;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class CrudTest {
    private static EntityManagerFactory emf;
    private static CustomHibernate db;
    private static final AtomicInteger seq = new AtomicInteger();

    @BeforeAll
    static void start() {
        emf = Persistence.createEntityManagerFactory("PetCareTest");
        db = new CustomHibernate(emf);
    }

    @AfterAll
    static void stop() {
        emf.close();
    }

    private static String uniq(String prefix) {
        return prefix + seq.incrementAndGet();
    }

    private static <U extends User> U fill(U user, String prefix) {
        user.setUsername(uniq(prefix));
        user.setName("Name");
        user.setPasswordHash("hash");
        return user;
    }

    private static Address address() {
        Address address = new Address();
        address.setStreet("Main 1");
        address.setCity("Kaunas");
        return address;
    }

    private static PetOwner newOwner() {
        PetOwner owner = fill(new PetOwner(), "owner");
        owner.setAddress(address());
        return owner;
    }

    private static Company newCompany() {
        Company company = new Company();
        company.setName(uniq("Company"));
        company.setAddress(address());
        return company;
    }

    private static PetService newService(Company company, String title, double price) {
        PetService service = new PetService();
        service.setTitle(title);
        service.setServiceType(ServiceType.WALKING);
        service.setLocation(ServiceLocation.OUTDOORS);
        service.setPrice(price);
        service.getAllowedSpecies().add(PetSpecies.DOG);
        service.setCompany(company);
        return service;
    }

    private static Pet newPet(String name) {
        Pet pet = new Pet();
        pet.setName(name);
        pet.setSpecies(PetSpecies.DOG);
        pet.setSize(PetSize.MEDIUM);
        return pet;
    }

    private static Reservation newReservation(PetOwner owner, Pet pet, PetService service, Caretaker caretaker) {
        Reservation reservation = new Reservation();
        reservation.setPetOwner(owner);
        reservation.setPet(pet);
        reservation.setService(service);
        reservation.setCaretaker(caretaker);
        reservation.setStartTime(LocalDateTime.now());
        reservation.setEndTime(LocalDateTime.now().plusHours(1));
        reservation.setPrice(service.getPrice());
        return reservation;
    }

    /** Persisted owner + pet, company + service + caretaker, and a reservation tying them together. */
    private record Graph(PetOwner owner, Pet pet, Company company, PetService service, Caretaker caretaker,
                         Reservation reservation) {
    }

    private static Graph graph() {
        PetOwner owner = newOwner();
        owner.addPet(newPet("Rex"));
        owner = db.create(owner);
        Company company = db.create(newCompany());
        PetService service = db.create(newService(company, uniq("svc"), 10));
        Caretaker caretaker = fill(new Caretaker(), "care");
        caretaker.setCompany(company);
        caretaker = db.create(caretaker);
        Pet pet = owner.getPets().get(0);
        Reservation reservation = db.createReservation(newReservation(owner, pet, service, caretaker));
        return new Graph(owner, pet, company, service, caretaker, reservation);
    }

    @Test
    void usersAndAddressCrud() {
        Administrator admin = db.create(fill(new Administrator(), "admin"));
        Company company = db.create(newCompany());
        CompanyManager manager = fill(new CompanyManager(), "mgr");
        manager.setCompany(company);
        manager = db.create(manager);
        Caretaker caretaker = db.create(fill(new Caretaker(), "care"));
        PetOwner owner = db.create(newOwner());

        assertInstanceOf(Administrator.class, db.findById(User.class, admin.getId()));
        assertInstanceOf(CompanyManager.class, db.findById(User.class, manager.getId()));
        assertInstanceOf(Caretaker.class, db.findById(User.class, caretaker.getId()));
        assertInstanceOf(PetOwner.class, db.findById(User.class, owner.getId()));
        assertEquals(owner.getId(), db.findUserByUsername(owner.getUsername()).orElseThrow().getId());
        assertTrue(db.findUserByUsername("nobody-here").isEmpty());

        admin.setName("Changed");
        db.update(admin);
        assertEquals("Changed", db.findById(Administrator.class, admin.getId()).getName());

        Administrator twin = fill(new Administrator(), "x");
        twin.setUsername(admin.getUsername());
        DataAccessException dup = assertThrows(DataAccessException.class, () -> db.create(twin));
        assertTrue(dup.getMessage().startsWith("create"), dup.getMessage());

        int addressId = owner.getAddress().getId();
        Address address = db.findById(Address.class, addressId);
        address.setCity("Vilnius");
        db.update(address);
        assertEquals("Vilnius", db.findById(Address.class, addressId).getCity());

        db.delete(PetOwner.class, owner.getId());
        assertNull(db.findById(User.class, owner.getId()));
        assertNull(db.findById(Address.class, addressId), "owner address is a part of owner");
        db.delete(Administrator.class, admin.getId());
        db.delete(CompanyManager.class, manager.getId());
        db.delete(Caretaker.class, caretaker.getId());
        assertNull(db.findById(User.class, admin.getId()));
        assertThrows(DataAccessException.class, () -> db.delete(Administrator.class, admin.getId()));
    }

    @Test
    void companyServicesAndPetsComponents() {
        Company company = db.create(newCompany());
        int companyAddressId = company.getAddress().getId();
        company.addService(newService(company, uniq("svc"), 5));
        company = db.update(company);
        PetService service = company.getServices().get(0);
        assertNotEquals(0, service.getId());

        company.removeService(service);
        company = db.update(company);
        assertNull(db.findById(PetService.class, service.getId()), "removing the part deletes the row");

        company.setName("Renamed");
        db.update(company);
        assertEquals("Renamed", db.findById(Company.class, company.getId()).getName());
        db.delete(Company.class, company.getId());
        assertNull(db.findById(Company.class, company.getId()));
        assertNull(db.findById(Address.class, companyAddressId));

        PetOwner owner = db.create(newOwner());
        owner.addPet(newPet("Tom"));
        owner = db.update(owner);
        Pet pet = owner.getPets().get(0);
        pet.setName("Tommy");
        db.update(pet);
        assertEquals("Tommy", db.findById(Pet.class, pet.getId()).getName());
        owner.removePet(owner.getPets().get(0));
        owner = db.update(owner);
        assertNull(db.findById(Pet.class, pet.getId()));
        owner.addPet(newPet("Last"));
        owner = db.update(owner);
        int lastPetId = owner.getPets().get(0).getId();
        db.delete(PetOwner.class, owner.getId());
        assertNull(db.findById(Pet.class, lastPetId), "deleting parent deletes parts");
    }

    @Test
    void caretakerWorkDaysBreaksAndTimeOffs() {
        Caretaker caretaker = fill(new Caretaker(), "care");
        WorkDay day = new WorkDay();
        day.setDayOfWeek(DayOfWeek.MONDAY);
        day.setStartTime(LocalTime.of(9, 0));
        day.setEndTime(LocalTime.of(17, 0));
        WorkBreak lunch = new WorkBreak();
        lunch.setStartTime(LocalTime.of(12, 0));
        lunch.setEndTime(LocalTime.of(13, 0));
        day.addBreak(lunch);
        caretaker.addWorkDay(day);
        TimeOff off = new TimeOff();
        off.setStartDate(LocalDate.now());
        off.setEndDate(LocalDate.now().plusDays(3));
        off.setType(TimeOffType.VACATION);
        caretaker.addTimeOff(off);
        caretaker = db.create(caretaker);

        int dayId = day.getId(), breakId = lunch.getId(), offId = off.getId();
        assertEquals(LocalTime.of(12, 0), db.findById(WorkBreak.class, breakId).getStartTime());

        TimeOff storedOff = db.findById(TimeOff.class, offId);
        storedOff.setReason("Rest");
        db.update(storedOff);
        assertEquals("Rest", db.findById(TimeOff.class, offId).getReason());

        WorkDay managedDay = caretaker.getWorkDays().get(0);
        managedDay.removeBreak(managedDay.getBreaks().get(0));
        caretaker.removeTimeOff(caretaker.getTimeOffs().get(0));
        caretaker = db.update(caretaker);
        assertNull(db.findById(WorkBreak.class, breakId));
        assertNull(db.findById(TimeOff.class, offId));
        assertNotNull(db.findById(WorkDay.class, dayId));

        caretaker.getWorkDays().get(0).addBreak(new WorkBreak());
        caretaker = db.update(caretaker);
        int newBreakId = caretaker.getWorkDays().get(0).getBreaks().get(0).getId();
        db.delete(Caretaker.class, caretaker.getId());
        assertNull(db.findById(WorkDay.class, dayId));
        assertNull(db.findById(WorkBreak.class, newBreakId));
    }

    @Test
    void reservationComponentsAndDelete() {
        Graph g = graph();
        Reservation reservation = g.reservation();
        assertEquals(ReservationStatus.PENDING, db.findById(Reservation.class, reservation.getId()).getStatus());

        reservation.changeStatus(ReservationStatus.CONFIRMED);
        Message message = new Message();
        message.setText("Hello");
        message.setSender(g.owner());
        reservation.addMessage(message);
        ServiceReport report = new ServiceReport();
        report.setActionsDescription("Walked");
        ReportPhoto photo = new ReportPhoto();
        photo.setFilePath("a.png");
        report.addPhoto(photo);
        Incident incident = new Incident();
        incident.setDescription("Bark");
        report.addIncident(incident);
        reservation.setReport(report);
        reservation = db.update(reservation);

        int changeId = reservation.getStatusChanges().get(0).getId();
        int messageId = reservation.getMessages().get(0).getId();
        int reportId = reservation.getReport().getId();
        int photoId = reservation.getReport().getPhotos().get(0).getId();
        int incidentId = reservation.getReport().getIncidents().get(0).getId();
        assertEquals(ReservationStatus.CONFIRMED, db.findById(StatusChange.class, changeId).getNewStatus());
        assertEquals("Hello", db.findById(Message.class, messageId).getText());
        assertEquals(IncidentStatus.CREATED, db.findById(Incident.class, incidentId).getStatus());
        assertEquals("a.png", db.findById(ReportPhoto.class, photoId).getFilePath());

        Message storedMessage = db.findById(Message.class, messageId);
        storedMessage.setText("Edited");
        storedMessage.setEdited(true);
        db.update(storedMessage);
        assertTrue(db.findById(Message.class, messageId).isEdited());
        Incident storedIncident = db.findById(Incident.class, incidentId);
        storedIncident.setStatus(IncidentStatus.RESOLVED);
        db.update(storedIncident);
        assertEquals(IncidentStatus.RESOLVED, db.findById(Incident.class, incidentId).getStatus());

        reservation.getReport().removePhoto(reservation.getReport().getPhotos().get(0));
        reservation.removeMessage(reservation.getMessages().get(0));
        reservation = db.update(reservation);
        assertNull(db.findById(ReportPhoto.class, photoId));
        assertNull(db.findById(Message.class, messageId));
        assertNotNull(db.findById(Incident.class, incidentId));

        db.delete(Reservation.class, reservation.getId());
        assertNull(db.findById(StatusChange.class, changeId));
        assertNull(db.findById(ServiceReport.class, reportId));
        assertNull(db.findById(Incident.class, incidentId));
        assertNotNull(db.findById(Pet.class, g.pet().getId()), "pet is not a part of the reservation");
    }

    @Test
    void reviewRules() {
        Graph g = graph();
        Reservation pending = g.reservation();
        Review early = review(pending, g.owner(), 5);
        IllegalStateException notCompleted = assertThrows(IllegalStateException.class, () -> db.createReview(early));
        assertTrue(notCompleted.getMessage().contains("COMPLETED"));

        pending.changeStatus(ReservationStatus.COMPLETED);
        Reservation done = db.update(pending);
        Review ownerReview = db.createReview(review(done, g.owner(), 4));
        assertThrows(IllegalStateException.class, () -> db.createReview(review(done, g.owner(), 5)));
        Review caretakerReview = db.createReview(review(done, g.caretaker(), 5));
        PetOwner stranger = db.create(newOwner());
        assertThrows(IllegalStateException.class, () -> db.createReview(review(done, stranger, 1)));

        assertEquals(2, db.findWhere(Review.class, "e.reservation.id = :r", Map.of("r", done.getId())).size());
        ownerReview.setRating(2);
        db.update(ownerReview);
        assertEquals(2, db.findById(Review.class, ownerReview.getId()).getRating());
        db.delete(Review.class, ownerReview.getId());
        db.delete(Review.class, caretakerReview.getId());
        assertNull(db.findById(Review.class, ownerReview.getId()));
        db.createReview(review(done, g.owner(), 3));
    }

    private static Review review(Reservation reservation, User author, int rating) {
        Review review = new Review();
        review.setReservation(reservation);
        review.setAuthor(author);
        review.setRating(rating);
        return review;
    }

    @Test
    void commentReplyChainThreeLevels() {
        PetOwner author = db.create(newOwner());
        Company company = db.create(newCompany());
        Comment root = comment(author, "root");
        root.setCompany(company);
        Comment reply = comment(author, "reply");
        Comment nested = comment(author, "nested");
        reply.addReply(nested);
        root.addReply(reply);
        root = db.create(root);

        int replyId = root.getReplies().get(0).getId();
        int nestedId = root.getReplies().get(0).getReplies().get(0).getId();
        assertNotNull(db.findById(Comment.class, nestedId).getDateCreated());
        assertEquals(3, db.findWhere(Comment.class, "e.author.id = :a", Map.of("a", author.getId())).size());

        root.setText("root edited");
        root = db.update(root);
        assertEquals("root edited", db.findById(Comment.class, root.getId()).getText());
        assertNotNull(db.findById(Comment.class, root.getId()).getDateEdited());

        root.getReplies().get(0).removeReply(root.getReplies().get(0).getReplies().get(0));
        root = db.update(root);
        assertNull(db.findById(Comment.class, nestedId));
        assertNotNull(db.findById(Comment.class, replyId));

        root.getReplies().get(0).addReply(comment(author, "again"));
        root = db.update(root);
        int againId = root.getReplies().get(0).getReplies().get(0).getId();
        db.delete(Comment.class, root.getId());
        assertNull(db.findById(Comment.class, replyId));
        assertNull(db.findById(Comment.class, againId));
    }

    private static Comment comment(User author, String text) {
        Comment comment = new Comment();
        comment.setAuthor(author);
        comment.setText(text);
        return comment;
    }

    @Test
    void serviceDeletionAndReservationRules() {
        Graph g = graph();
        assertEquals(ServiceRemoval.DEACTIVATED, db.deleteOrDeactivateService(g.service().getId()));
        PetService kept = db.findById(PetService.class, g.service().getId());
        assertNotNull(kept);
        assertFalse(kept.isActive());
        assertThrows(IllegalStateException.class,
                () -> db.createReservation(newReservation(g.owner(), g.pet(), kept, g.caretaker())));

        PetService unused = db.create(newService(g.company(), uniq("svc"), 1));
        assertEquals(ServiceRemoval.DELETED, db.deleteOrDeactivateService(unused.getId()));
        assertNull(db.findById(PetService.class, unused.getId()));
        assertThrows(DataAccessException.class, () -> db.deleteOrDeactivateService(unused.getId()));

        PetService away = newService(g.company(), uniq("svc"), 1);
        away.setTemporarilyUnavailable(true);
        PetService awayStored = db.create(away);
        assertThrows(IllegalStateException.class,
                () -> db.createReservation(newReservation(g.owner(), g.pet(), awayStored, g.caretaker())));

        PetService open = db.create(newService(g.company(), uniq("svc"), 1));
        g.owner().setBlocked(true);
        PetOwner blocked = db.update(g.owner());
        IllegalStateException e = assertThrows(IllegalStateException.class,
                () -> db.createReservation(newReservation(blocked, g.pet(), open, g.caretaker())));
        assertTrue(e.getMessage().contains("Blocked"));
    }

    @Test
    void findWhereFiltersSubset() {
        Company company = db.create(newCompany());
        String tag = uniq("filter");
        db.create(newService(company, tag + "cheap", 10));
        db.create(newService(company, tag + "dear", 50));
        PetService inactive = newService(company, tag + "off", 5);
        inactive.setActive(false);
        db.create(inactive);

        var found = db.findWhere(PetService.class,
                "e.isActive = true and e.price <= :max and e.title like :t",
                Map.of("max", 20.0, "t", tag + "%"));
        assertEquals(1, found.size());
        assertEquals(tag + "cheap", found.get(0).getTitle());
        assertTrue(db.findAll(PetService.class).size() >= 3);
    }
}
