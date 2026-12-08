package com.petcare.desktop.logic;

import com.petcare.desktop.hibernate.CustomHibernate;
import com.petcare.desktop.model.*;
import com.petcare.desktop.utils.PasswordUtils;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Set;

/**
 * Fills an empty database with the demo data from docs/api-contract.md ("Demo data"),
 * plus a few services, one completed and one pending reservation, reviews and comments,
 * so every screen has something to show.
 */
public class DemoData {

    /** Returns true if the database was empty and demo data was created. */
    public static boolean createIfEmpty(CustomHibernate db) {
        if (!db.findAll(User.class).isEmpty()) {
            return false;
        }
        Company company = db.create(createCompany());

        Administrator admin = new Administrator();
        fillUser(admin, "admin", "Adomas", "Adminas");
        db.create(admin);

        CompanyManager manager = new CompanyManager();
        fillUser(manager, "manager", "Monika", "Vadove");
        manager.setCompany(company);
        db.create(manager);

        Caretaker caretaker = db.create(createCaretaker(company));
        PetOwner owner = db.create(createOwner());

        PetOwner blocked = new PetOwner();
        fillUser(blocked, "blocked", "Blokas", "Blokaitis");
        blocked.setBlocked(true);
        db.create(blocked);

        PetService walk = db.create(createService(company, caretaker, "Dog walk 1h", ServiceType.WALKING,
                ServiceLocation.OUTDOORS, 15, 60, Set.of(PetSpecies.DOG), Set.of(PetSize.values())));
        PetService sitting = db.create(createService(company, caretaker, "Cat sitting at home", ServiceType.SITTING,
                ServiceLocation.AT_CLIENT_HOME, 20, 120, Set.of(PetSpecies.CAT), Set.of(PetSize.values())));
        db.create(createService(company, caretaker, "Grooming", ServiceType.GROOMING, ServiceLocation.AT_PROVIDER,
                35, 90, Set.of(PetSpecies.DOG, PetSpecies.CAT), Set.of(PetSize.SMALL, PetSize.MEDIUM)));

        Pet rex = owner.getPets().get(0);
        Pet murka = owner.getPets().get(1);
        Reservation done = db.create(createCompletedReservation(owner, rex, walk, caretaker));
        db.create(createPendingReservation(owner, murka, sitting, caretaker));

        db.create(createReview(done, owner, null, company, 5, null, "Great walk, Rex was happy."));
        db.create(createReview(done, caretaker, owner, null, 5, 4, "Rex pulls the leash a bit."));
        db.create(createComments(company, owner, manager));
        return true;
    }

    private static void fillUser(User user, String login, String name, String surname) {
        user.setUsername(login);
        user.setPasswordHash(PasswordUtils.hash(login));
        user.setName(name);
        user.setSurname(surname);
        user.setEmail(login + "@petcare.lt");
        user.setPhone("+37060000000");
    }

    private static Address address(String street, double latitude, double longitude) {
        Address address = new Address();
        address.setStreet(street);
        address.setCity("Vilnius");
        address.setPostalCode("01100");
        address.setCountry("Lithuania");
        address.setLatitude(latitude);
        address.setLongitude(longitude);
        return address;
    }

    private static Company createCompany() {
        Company company = new Company();
        company.setName("Happy Paws");
        company.setCompanyCode("123456789");
        company.setWebsite("https://happypaws.lt");
        company.setDescription("Dog walking, cat sitting and grooming in Vilnius.");
        company.setAddress(address("Gedimino pr. 1", 54.6872, 25.2797));
        return company;
    }

    private static Caretaker createCaretaker(Company company) {
        Caretaker caretaker = new Caretaker();
        fillUser(caretaker, "caretaker", "Petras", "Petraitis");
        caretaker.setCompany(company);
        caretaker.setEmploymentDate(LocalDate.of(2024, 1, 15));
        caretaker.setBio("Loves dogs and cats.");
        caretaker.setMaxConcurrentPets(2);
        DayOfWeek[] weekDays = {DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY,
                DayOfWeek.FRIDAY};
        for (DayOfWeek day : weekDays) {
            WorkDay workDay = new WorkDay();
            workDay.setDayOfWeek(day);
            workDay.setStartTime(LocalTime.of(9, 0));
            workDay.setEndTime(LocalTime.of(17, 0));
            WorkBreak lunch = new WorkBreak();
            lunch.setStartTime(LocalTime.of(12, 0));
            lunch.setEndTime(LocalTime.of(13, 0));
            workDay.addBreak(lunch);
            caretaker.addWorkDay(workDay);
        }
        return caretaker;
    }

    private static PetOwner createOwner() {
        PetOwner owner = new PetOwner();
        fillUser(owner, "owner", "Ona", "Onaite");
        owner.setBirthDate(LocalDate.of(1990, 5, 20));
        owner.setAddress(address("Pilies g. 10", 54.6833, 25.2890));
        owner.addPet(createPet("Rex", PetSpecies.DOG, PetSize.LARGE, "Labrador"));
        owner.addPet(createPet("Murka", PetSpecies.CAT, PetSize.SMALL, "Siamese"));
        return owner;
    }

    private static Pet createPet(String name, PetSpecies species, PetSize size, String breed) {
        Pet pet = new Pet();
        pet.setName(name);
        pet.setSpecies(species);
        pet.setSize(size);
        pet.setBreed(breed);
        pet.setBirthDate(LocalDate.of(2020, 5, 1));
        return pet;
    }

    private static PetService createService(Company company, Caretaker caretaker, String title, ServiceType type,
                                            ServiceLocation location, double price, int minutes,
                                            Set<PetSpecies> species, Set<PetSize> sizes) {
        PetService service = new PetService();
        service.setTitle(title);
        service.setDescription(title + " by Happy Paws.");
        service.setServiceType(type);
        service.setLocation(location);
        service.setPrice(price);
        service.setDurationMinutes(minutes);
        service.getAllowedSpecies().addAll(species);
        service.getAllowedSizes().addAll(sizes);
        service.setCompany(company);
        service.getCaretakers().add(caretaker);
        return service;
    }

    private static Reservation newReservation(PetOwner owner, Pet pet, PetService service, Caretaker caretaker,
                                              LocalDateTime start) {
        Reservation reservation = new Reservation();
        reservation.setPetOwner(owner);
        reservation.setPet(pet);
        reservation.setService(service);
        reservation.setCaretaker(caretaker);
        reservation.setStartTime(start);
        reservation.setEndTime(start.plusMinutes(service.getDurationMinutes()));
        reservation.setPrice(service.getPrice());
        return reservation;
    }

    private static Reservation createCompletedReservation(PetOwner owner, Pet rex, PetService walk,
                                                          Caretaker caretaker) {
        LocalDateTime start = LocalDate.now().minusWeeks(1).with(DayOfWeek.MONDAY).atTime(10, 0);
        Reservation reservation = newReservation(owner, rex, walk, caretaker, start);
        reservation.setComment("Rex is friendly but strong.");
        reservation.changeStatus(ReservationStatus.CONFIRMED);
        reservation.changeStatus(ReservationStatus.IN_PROGRESS);
        reservation.changeStatus(ReservationStatus.COMPLETED);

        Message question = new Message();
        question.setSender(owner);
        question.setText("Hi, Rex pulls on the leash, please hold it tight.");
        question.setSentAt(start.minusDays(1));
        question.setReadAt(start.minusDays(1).plusHours(1));
        reservation.addMessage(question);

        Message answer = new Message();
        answer.setSender(caretaker);
        answer.setText("No problem, we had a great walk in the park!");
        answer.setSentAt(start.plusHours(1));
        reservation.addMessage(answer);

        ServiceReport report = new ServiceReport();
        report.setActualStart(start.plusMinutes(2));
        report.setActualEnd(start.plusMinutes(62));
        report.setActionsDescription("Walked in Vingis park, gave water.");
        report.setWasFed(true);
        report.setDistanceWalkedKm(3.2);
        Incident incident = new Incident();
        incident.setDescription("Rex scratched his paw, the wound was cleaned.");
        report.addIncident(incident);
        reservation.setReport(report);
        return reservation;
    }

    private static Reservation createPendingReservation(PetOwner owner, Pet murka, PetService sitting,
                                                        Caretaker caretaker) {
        LocalDateTime start = LocalDate.now().plusWeeks(1).with(DayOfWeek.TUESDAY).atTime(10, 0);
        Reservation reservation = newReservation(owner, murka, sitting, caretaker, start);
        reservation.setComment("Murka needs her pills at 11:00.");
        return reservation;
    }

    private static Review createReview(Reservation reservation, User author, User reviewedUser,
                                       Company reviewedCompany, int rating, Integer petBehaviorRating,
                                       String text) {
        Review review = new Review();
        review.setReservation(reservation);
        review.setAuthor(author);
        review.setReviewedUser(reviewedUser);
        review.setReviewedCompany(reviewedCompany);
        review.setRating(rating);
        review.setPetBehaviorRating(petBehaviorRating);
        review.setComment(text);
        return review;
    }

    private static Comment createComments(Company company, PetOwner owner, CompanyManager manager) {
        Comment question = comment(company, owner, "Do you also walk large dogs?");
        Comment answer = comment(company, manager, "Yes, dogs of all sizes.");
        Comment thanks = comment(company, owner, "Great, thank you!");
        answer.addReply(thanks);
        question.addReply(answer);
        return question;
    }

    private static Comment comment(Company company, User author, String text) {
        Comment comment = new Comment();
        comment.setCompany(company);
        comment.setAuthor(author);
        comment.setText(text);
        return comment;
    }
}
