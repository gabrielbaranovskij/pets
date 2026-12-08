package com.petcare.api.dto;

import com.petcare.api.model.Incident;
import com.petcare.api.model.IncidentStatus;
import com.petcare.api.model.ReportPhoto;
import com.petcare.api.model.ServiceReport;
import com.petcare.api.utils.Format;

import java.util.ArrayList;
import java.util.List;

public record ReportDto(String actualStart, String actualEnd, String actionsDescription, boolean wasFed,
                        double distanceWalkedKm, List<PhotoDto> photos, List<IncidentDto> incidents) {

    public record PhotoDto(int id, String uploadedAt) {
        public static PhotoDto from(ReportPhoto photo) {
            return new PhotoDto(photo.getId(), Format.dateTime(photo.getUploadedAt()));
        }
    }

    public record IncidentDto(int id, String description, IncidentStatus status, String regDate) {
        public static IncidentDto from(Incident incident) {
            return new IncidentDto(incident.getId(), incident.getDescription(), incident.getStatus(),
                    Format.dateTime(incident.getRegDate()));
        }
    }

    // report is null when the caretaker has not created it yet
    public static ReportDto from(ServiceReport report) {
        if (report == null) {
            return new ReportDto(null, null, null, false, 0, new ArrayList<>(), new ArrayList<>());
        }
        List<PhotoDto> photos = new ArrayList<>();
        for (ReportPhoto photo : report.getPhotos()) {
            photos.add(PhotoDto.from(photo));
        }
        List<IncidentDto> incidents = new ArrayList<>();
        for (Incident incident : report.getIncidents()) {
            incidents.add(IncidentDto.from(incident));
        }
        return new ReportDto(Format.dateTime(report.getActualStart()), Format.dateTime(report.getActualEnd()),
                report.getActionsDescription(), report.isWasFed(), report.getDistanceWalkedKm(), photos, incidents);
    }
}
