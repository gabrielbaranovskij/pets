package com.petcare.api.controllers;

import com.petcare.api.dto.ReportDto;
import com.petcare.api.logic.ReservationRules;
import com.petcare.api.logic.TokenStore;
import com.petcare.api.model.Incident;
import com.petcare.api.model.ReportPhoto;
import com.petcare.api.model.Reservation;
import com.petcare.api.model.ServiceReport;
import com.petcare.api.model.User;
import com.petcare.api.repositories.IncidentRepository;
import com.petcare.api.repositories.ReportPhotoRepository;
import com.petcare.api.repositories.ReservationRepository;
import com.petcare.api.repositories.ServiceReportRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Base64;

@RestController
public class ReportController {

    public record ReportFields(LocalDateTime actualStart, LocalDateTime actualEnd, String actionsDescription,
                               Boolean wasFed, Double distanceWalkedKm) {
    }

    public record PhotoUpload(String base64) {
    }

    public record NewIncident(String description) {
    }

    // Absolute path, so the desktop app (other working folder) can open the saved photos too.
    private static final Path UPLOADS_DIR = Path.of("uploads").toAbsolutePath();

    private final ReservationRepository reservationRepository;
    private final ServiceReportRepository serviceReportRepository;
    private final ReportPhotoRepository reportPhotoRepository;
    private final IncidentRepository incidentRepository;
    private final ReservationRules reservationRules;
    private final TokenStore tokenStore;

    public ReportController(ReservationRepository reservationRepository,
                            ServiceReportRepository serviceReportRepository,
                            ReportPhotoRepository reportPhotoRepository, IncidentRepository incidentRepository,
                            ReservationRules reservationRules, TokenStore tokenStore) {
        this.reservationRepository = reservationRepository;
        this.serviceReportRepository = serviceReportRepository;
        this.reportPhotoRepository = reportPhotoRepository;
        this.incidentRepository = incidentRepository;
        this.reservationRules = reservationRules;
        this.tokenStore = tokenStore;
    }

    @GetMapping("/reservations/{reservationId}/report")
    public ReportDto get(@RequestHeader(value = "Authorization", required = false) String token,
                         @PathVariable int reservationId) {
        User user = tokenStore.currentUser(token);
        return ReportDto.from(reservationRules.findVisible(user, reservationId).getReport());
    }

    @PutMapping("/reservations/{reservationId}/report")
    public ReportDto save(@RequestHeader(value = "Authorization", required = false) String token,
                          @PathVariable int reservationId, @RequestBody ReportFields request) {
        Reservation reservation = findReservationOfCaretaker(token, reservationId);
        ServiceReport report = reportOf(reservation);
        report.setActualStart(request.actualStart());
        report.setActualEnd(request.actualEnd());
        report.setActionsDescription(request.actionsDescription());
        report.setWasFed(Boolean.TRUE.equals(request.wasFed()));
        report.setDistanceWalkedKm(request.distanceWalkedKm() == null ? 0 : request.distanceWalkedKm());
        return ReportDto.from(serviceReportRepository.save(report));
    }

    @PostMapping("/reservations/{reservationId}/report/photos")
    @ResponseStatus(HttpStatus.CREATED)
    public ReportDto.PhotoDto addPhoto(@RequestHeader(value = "Authorization", required = false) String token,
                                       @PathVariable int reservationId, @RequestBody PhotoUpload request) {
        Reservation reservation = findReservationOfCaretaker(token, reservationId);
        ServiceReport report = reportOf(reservation);

        ReportPhoto photo = new ReportPhoto();
        photo.setReport(report);
        photo.setFilePath(saveJpegFile(report.getId(), decodeBase64(request.base64())).toString());
        return ReportDto.PhotoDto.from(reportPhotoRepository.save(photo));
    }

    @GetMapping("/photos/{id}")
    public ResponseEntity<byte[]> photo(@RequestHeader(value = "Authorization", required = false) String token,
                                        @PathVariable int id) {
        User user = tokenStore.currentUser(token);
        ReportPhoto photo = reportPhotoRepository.findById(id).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Photo not found"));
        Reservation reservation = reservationRepository.findByReportId(photo.getReport().getId()).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Photo does not belong to a reservation"));
        if (!reservationRules.canSee(user, reservation)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This is not your reservation");
        }
        return ResponseEntity.ok().contentType(MediaType.IMAGE_JPEG).body(readFile(photo.getFilePath()));
    }

    @PostMapping("/reservations/{reservationId}/report/incidents")
    @ResponseStatus(HttpStatus.CREATED)
    public ReportDto.IncidentDto addIncident(@RequestHeader(value = "Authorization", required = false) String token,
                                             @PathVariable int reservationId, @RequestBody NewIncident request) {
        Reservation reservation = findReservationOfCaretaker(token, reservationId);
        if (request.description() == null || request.description().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Incident description is required");
        }
        Incident incident = new Incident();
        incident.setReport(reportOf(reservation));
        incident.setDescription(request.description());
        return ReportDto.IncidentDto.from(incidentRepository.save(incident));
    }

    private Reservation findReservationOfCaretaker(String token, int reservationId) {
        User user = tokenStore.currentUser(token);
        Reservation reservation = reservationRules.findVisible(user, reservationId);
        boolean isItsCaretaker = reservation.getCaretaker() != null && reservation.getCaretaker().getId() == user.getId();
        if (!isItsCaretaker) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the caretaker of this reservation can do this");
        }
        return reservation;
    }

    private ServiceReport reportOf(Reservation reservation) {
        if (reservation.getReport() != null) {
            return reservation.getReport();
        }
        ServiceReport report = serviceReportRepository.save(new ServiceReport());
        reservation.setReport(report);
        reservationRepository.save(reservation);
        return report;
    }

    private byte[] decodeBase64(String base64) {
        if (base64 == null || base64.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "base64 is required");
        }
        try {
            return Base64.getDecoder().decode(base64);
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "base64 is not valid");
        }
    }

    private Path saveJpegFile(int reportId, byte[] bytes) {
        Path file = UPLOADS_DIR.resolve("report-" + reportId + "-" + System.currentTimeMillis() + ".jpg");
        try {
            Files.createDirectories(UPLOADS_DIR);
            return Files.write(file, bytes);
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Could not save the photo: " + e.getMessage(), e);
        }
    }

    private byte[] readFile(String filePath) {
        try {
            return Files.readAllBytes(Path.of(filePath));
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Photo file is missing on the server", e);
        }
    }
}
