package com.petcare.api;

import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManager;
import com.petcare.api.model.*;
import com.petcare.api.repositories.CompanyRepository;
import com.petcare.api.repositories.PetServiceRepository;
import com.petcare.api.repositories.ReservationRepository;
import com.petcare.api.repositories.UserRepository;
import com.petcare.api.utils.PasswordUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class PetCareApiTest {

    @Autowired MockMvc mockMvc;
    @Autowired EntityManager entityManager;
    @Autowired CompanyRepository companyRepository;
    @Autowired UserRepository userRepository;
    @Autowired PetServiceRepository petServiceRepository;
    @Autowired ReservationRepository reservationRepository;

    // A Monday in the future, so the caretaker works and no slot is "in the past"
    final LocalDate monday = LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.MONDAY));
    int serviceId;
    int caretakerId;
    int rexId;
    int murkaId;
    int otherOwnerReservationId;

    @BeforeEach
    void createDemoData() {
        Company company = new Company();
        company.setName("Happy Paws");
        Address address = new Address();
        address.setCity("Vilnius");
        company.setAddress(address);
        companyRepository.save(company);

        Caretaker caretaker = new Caretaker();
        fillUser(caretaker, "caretaker");
        caretaker.setCompany(company);
        caretaker.setMaxConcurrentPets(2);
        WorkDay workDay = new WorkDay();
        workDay.setDayOfWeek(DayOfWeek.MONDAY);
        workDay.setStartTime(LocalTime.of(9, 0));
        workDay.setEndTime(LocalTime.of(17, 0));
        WorkBreak lunch = new WorkBreak();
        lunch.setStartTime(LocalTime.of(12, 0));
        lunch.setEndTime(LocalTime.of(13, 0));
        workDay.addBreak(lunch);
        caretaker.addWorkDay(workDay);

        CompanyManager manager = new CompanyManager();
        fillUser(manager, "manager");
        manager.setCompany(company);

        PetService service = new PetService();
        service.setTitle("Dog walk 1h");
        service.setServiceType(ServiceType.WALKING);
        service.setLocation(ServiceLocation.OUTDOORS);
        service.setPrice(15);
        service.setDurationMinutes(60);
        service.getAllowedSpecies().addAll(List.of(PetSpecies.DOG, PetSpecies.CAT));
        service.getAllowedSizes().addAll(List.of(PetSize.values()));
        service.setCompany(company);

        userRepository.save(caretaker);
        userRepository.save(manager);
        service.getCaretakers().add(caretaker);
        serviceId = petServiceRepository.save(service).getId();
        caretakerId = caretaker.getId();

        PetOwner owner = ownerWithPet("owner", "Rex", PetSpecies.DOG, PetSize.LARGE);
        Pet murka = new Pet();
        murka.setName("Murka");
        murka.setSpecies(PetSpecies.CAT);
        murka.setSize(PetSize.SMALL);
        owner.addPet(murka);
        owner = userRepository.save(owner) instanceof PetOwner saved ? saved : owner;
        rexId = owner.getPets().get(0).getId();
        murkaId = owner.getPets().get(1).getId();

        PetOwner otherOwner = ownerWithPet("other", "Bobik", PetSpecies.DOG, PetSize.SMALL);
        otherOwnerReservationId = reservationFor(otherOwner, service, caretaker);

        PetOwner blocked = ownerWithPet("blocked", "Tom", PetSpecies.CAT, PetSize.SMALL);
        blocked.setBlocked(true);
        userRepository.save(blocked);
        fillAndSave(new Administrator(), "admin");
    }

    @Test
    void loginWorksFailsAndBlocked() throws Exception {
        String ok = send(HttpMethod.POST, "/validateUser", null, login("owner", "owner"), 200);
        assertEquals("PET_OWNER", JsonPath.read(ok, "$.role"));
        assertTrue(((String) JsonPath.read(ok, "$.token")).length() > 10);

        String wrong = send(HttpMethod.POST, "/validateUser", null, login("owner", "nope"), 401);
        assertEquals("Wrong login or password", JsonPath.read(wrong, "$.message"));

        send(HttpMethod.POST, "/validateUser", null, login("blocked", "blocked"), 403);
        send(HttpMethod.GET, "/reservations", null, null, 401);
        send(HttpMethod.GET, "/reservations", "unknown-token", null, 401);
    }

    @Test
    void ownerSeesOnlyOwnReservations() throws Exception {
        String owner = tokenOf("owner");
        assertEquals(0, count(send(HttpMethod.GET, "/reservations", owner, null, 200)));
        send(HttpMethod.GET, "/reservations/" + otherOwnerReservationId, owner, null, 403);

        reserve(owner, rexId, "09:00", 201);
        assertEquals(1, count(send(HttpMethod.GET, "/reservations", owner, null, 200)));
        assertEquals(1, count(send(HttpMethod.GET, "/reservations", tokenOf("other"), null, 200)));
        assertEquals(2, count(send(HttpMethod.GET, "/reservations", tokenOf("admin"), null, 200)));
        assertEquals(2, count(send(HttpMethod.GET, "/reservations", tokenOf("manager"), null, 200)));
    }

    @Test
    void freeSlotsSkipBreakAndFullHours() throws Exception {
        String owner = tokenOf("owner");
        String slotsUrl = "/services/" + serviceId + "/free-slots?date=" + monday;

        String slots = send(HttpMethod.GET, slotsUrl, owner, null, 200);
        assertEquals(7, count(slots));
        assertTrue(!slots.contains("\"start\":\"" + monday + "T12:00"), "lunch break must be skipped");

        reserve(owner, rexId, "09:00", 201);
        assertEquals(7, count(send(HttpMethod.GET, slotsUrl, owner, null, 200)));
        reserve(owner, murkaId, "09:00", 201);
        assertEquals(6, count(send(HttpMethod.GET, slotsUrl, owner, null, 200)));
    }

    @Test
    void createReservationChecksSlotAndPet() throws Exception {
        String owner = tokenOf("owner");
        String created = reserve(owner, rexId, "10:00", 201);
        assertEquals("PENDING", JsonPath.read(created, "$.status"));
        assertEquals(15.0, JsonPath.read(created, "$.price"));
        assertEquals(monday + "T11:00", JsonPath.read(created, "$.endTime"));

        reserve(owner, rexId, "12:00", 409);
        send(HttpMethod.POST, "/reservations", tokenOf("caretaker"), reservationJson(rexId, "10:00"), 403);
    }

    @Test
    void petsAreManagedByOwnerAndKeptWhenReserved() throws Exception {
        String owner = tokenOf("owner");
        String pet = "{\"name\":\"Kiwi\",\"species\":\"BIRD\",\"size\":\"SMALL\",\"birthDate\":\"2020-05-01\"}";
        String created = send(HttpMethod.POST, "/pets", owner, pet, 201);
        assertEquals("2020-05-01", JsonPath.read(created, "$.birthDate"));
        assertEquals(3, count(send(HttpMethod.GET, "/pets", owner, null, 200)));

        reserve(owner, rexId, "10:00", 201);
        send(HttpMethod.DELETE, "/pets/" + rexId, owner, null, 409);
        send(HttpMethod.DELETE, "/pets/" + (int) JsonPath.read(created, "$.id"), owner, null, 204);
        send(HttpMethod.PUT, "/pets/" + rexId, tokenOf("other"), pet, 403);
    }

    @Test
    void statusChangeFollowsRules() throws Exception {
        String owner = tokenOf("owner");
        String caretaker = tokenOf("caretaker");
        int id = JsonPath.read(reserve(owner, rexId, "10:00", 201), "$.id");
        String statusUrl = "/reservations/" + id + "/status";

        send(HttpMethod.PUT, statusUrl, owner, "{\"status\":\"CONFIRMED\"}", 409);
        send(HttpMethod.PUT, statusUrl, caretaker, "{\"status\":\"COMPLETED\"}", 409);
        String confirmed = send(HttpMethod.PUT, statusUrl, caretaker, "{\"status\":\"CONFIRMED\"}", 200);
        assertEquals("CONFIRMED", JsonPath.read(confirmed, "$.status"));
        send(HttpMethod.PUT, statusUrl, owner, "{\"status\":\"CANCELLED\"}", 200);
        send(HttpMethod.PUT, statusUrl, caretaker, "{\"status\":\"IN_PROGRESS\"}", 409);

        long savedChanges = entityManager.createQuery("select count(s) from StatusChange s", Long.class).getSingleResult();
        assertEquals(2, savedChanges);
    }

    @Test
    void reviewOnlyAfterCompletedAndOnlyOnce() throws Exception {
        String owner = tokenOf("owner");
        String caretaker = tokenOf("caretaker");
        int id = JsonPath.read(reserve(owner, rexId, "10:00", 201), "$.id");
        String reviewsUrl = "/reservations/" + id + "/reviews";
        String review = "{\"target\":\"COMPANY\",\"rating\":5,\"comment\":\"Great\"}";

        send(HttpMethod.POST, reviewsUrl, owner, review, 409);
        for (String status : List.of("CONFIRMED", "IN_PROGRESS", "COMPLETED")) {
            send(HttpMethod.PUT, "/reservations/" + id + "/status", caretaker, "{\"status\":\"" + status + "\"}", 200);
        }

        send(HttpMethod.POST, reviewsUrl, owner, "{\"target\":\"COMPANY\",\"rating\":9}", 400);
        String created = send(HttpMethod.POST, reviewsUrl, owner, review, 201);
        assertEquals("COMPANY", JsonPath.read(created, "$.target"));
        send(HttpMethod.POST, reviewsUrl, owner, review, 409);

        send(HttpMethod.POST, reviewsUrl, caretaker, "{\"target\":\"OWNER\",\"rating\":4}", 400);
        send(HttpMethod.POST, reviewsUrl, caretaker, "{\"target\":\"OWNER\",\"rating\":4,\"petBehaviorRating\":5}", 201);
        assertEquals(2, count(send(HttpMethod.GET, reviewsUrl, owner, null, 200)));
    }

    @Test
    void commentRepliesFormTree() throws Exception {
        String owner = tokenOf("owner");
        String manager = tokenOf("manager");
        int companyId = petServiceRepository.findById(serviceId).orElseThrow().getCompany().getId();
        String url = "/companies/" + companyId + "/comments";

        int first = JsonPath.read(send(HttpMethod.POST, url, owner, "{\"text\":\"Nice\",\"parentId\":null}", 201), "$.id");
        int reply = JsonPath.read(send(HttpMethod.POST, url, manager, "{\"text\":\"Thanks\",\"parentId\":" + first + "}", 201), "$.id");
        send(HttpMethod.POST, url, owner, "{\"text\":\"Welcome\",\"parentId\":" + reply + "}", 201);

        String tree = send(HttpMethod.GET, url, owner, null, 200);
        assertEquals(1, count(tree));
        assertEquals("Thanks", JsonPath.read(tree, "$[0].replies[0].text"));
        assertEquals("Welcome", JsonPath.read(tree, "$[0].replies[0].replies[0].text"));

        send(HttpMethod.PUT, "/comments/" + first, manager, "{\"text\":\"hacked\"}", 403);
        String edited = send(HttpMethod.PUT, "/comments/" + first, owner, "{\"text\":\"Very nice\"}", 200);
        assertEquals(true, JsonPath.read(edited, "$.edited"));
        send(HttpMethod.DELETE, "/comments/" + first, owner, null, 403);
        send(HttpMethod.DELETE, "/comments/" + first, tokenOf("admin"), null, 204);
        assertEquals(0, count(send(HttpMethod.GET, url, owner, null, 200)));
    }

    @Test
    void messagesAreMarkedReadAndReportHoldsPhoto() throws Exception {
        String owner = tokenOf("owner");
        String caretaker = tokenOf("caretaker");
        int id = JsonPath.read(reserve(owner, rexId, "10:00", 201), "$.id");
        String messagesUrl = "/reservations/" + id + "/messages";

        send(HttpMethod.POST, messagesUrl, owner, "{\"text\":\"Hello\"}", 201);
        String reservation = send(HttpMethod.GET, "/reservations/" + id, caretaker, null, 200);
        assertEquals(1, (int) JsonPath.read(reservation, "$.unreadMessages"));
        String firstRead = send(HttpMethod.GET, messagesUrl, caretaker, null, 200);
        Object readAtBefore = JsonPath.read(firstRead, "$[0].readAt");
        assertNull(readAtBefore);
        String secondRead = send(HttpMethod.GET, messagesUrl, caretaker, null, 200);
        assertTrue(JsonPath.read(secondRead, "$[0].readAt") != null);

        String reportUrl = "/reservations/" + id + "/report";
        send(HttpMethod.PUT, reportUrl, owner, "{\"wasFed\":true}", 403);
        send(HttpMethod.PUT, reportUrl, caretaker, "{\"actionsDescription\":\"Walked\",\"wasFed\":true,\"distanceWalkedKm\":3.2}", 200);
        String photo = send(HttpMethod.POST, reportUrl + "/photos", caretaker, "{\"base64\":\"/9j/4AAQSkZJRg==\"}", 201);
        send(HttpMethod.GET, "/photos/" + (int) JsonPath.read(photo, "$.id"), owner, null, 200);
        send(HttpMethod.POST, reportUrl + "/incidents", caretaker, "{\"description\":\"Dog barked\"}", 201);

        String report = send(HttpMethod.GET, reportUrl, owner, null, 200);
        assertEquals(1, count(JsonPath.read(report, "$.photos").toString()));
        assertEquals("CREATED", JsonPath.read(report, "$.incidents[0].status"));
    }

    @Test
    void searchFiltersAndSorts() throws Exception {
        String owner = tokenOf("owner");
        String url = "/services/search?type=WALKING&maxPrice=20&city=vilnius&species=DOG&date=" + monday + "&time=10:00&sort=price";
        assertEquals(1, count(send(HttpMethod.GET, url, owner, null, 200)));
        assertEquals(0, count(send(HttpMethod.GET, "/services/search?minPrice=50", owner, null, 200)));
        assertEquals(0, count(send(HttpMethod.GET, "/services/search?date=" + monday + "&time=12:00", owner, null, 200)));
    }

    private void fillUser(User user, String username) {
        user.setUsername(username);
        user.setPasswordHash(PasswordUtils.hash(username));
        user.setName(username);
        user.setSurname("Test");
    }

    private void fillAndSave(User user, String username) {
        fillUser(user, username);
        userRepository.save(user);
    }

    private PetOwner ownerWithPet(String username, String petName, PetSpecies species, PetSize size) {
        PetOwner owner = new PetOwner();
        fillUser(owner, username);
        Pet pet = new Pet();
        pet.setName(petName);
        pet.setSpecies(species);
        pet.setSize(size);
        owner.addPet(pet);
        return userRepository.save(owner) instanceof PetOwner saved ? saved : owner;
    }

    private int reservationFor(PetOwner owner, PetService service, Caretaker caretaker) {
        Reservation reservation = new Reservation();
        reservation.setPetOwner(owner);
        reservation.setPet(owner.getPets().get(0));
        reservation.setService(service);
        reservation.setCaretaker(caretaker);
        reservation.setStartTime(monday.atTime(15, 0));
        reservation.setEndTime(monday.atTime(16, 0));
        return reservationRepository.save(reservation).getId();
    }

    private String login(String user, String password) {
        return "{\"login\":\"" + user + "\",\"password\":\"" + password + "\"}";
    }

    private String tokenOf(String user) throws Exception {
        return JsonPath.read(send(HttpMethod.POST, "/validateUser", null, login(user, user), 200), "$.token");
    }

    private String reservationJson(int petId, String time) {
        return "{\"serviceId\":" + serviceId + ",\"petId\":" + petId + ",\"startTime\":\"" + monday + "T" + time
                + "\",\"caretakerId\":" + caretakerId + ",\"comment\":\"test\"}";
    }

    private String reserve(String token, int petId, String time, int expectedStatus) throws Exception {
        return send(HttpMethod.POST, "/reservations", token, reservationJson(petId, time), expectedStatus);
    }

    private int count(String jsonArray) {
        return JsonPath.<List<Object>>read(jsonArray, "$").size();
    }

    private String send(HttpMethod method, String url, String token, String body, int expectedStatus) throws Exception {
        MockHttpServletRequestBuilder builder = request(method, url);
        if (token != null) {
            builder.header("Authorization", token);
        }
        if (body != null) {
            builder.contentType(MediaType.APPLICATION_JSON).content(body);
        }
        var result = mockMvc.perform(builder).andReturn().getResponse();
        assertEquals(expectedStatus, result.getStatus(), method + " " + url + " -> " + result.getContentAsString());
        return result.getContentAsString();
    }
}
