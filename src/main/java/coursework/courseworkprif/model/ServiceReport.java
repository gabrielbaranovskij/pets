package coursework.courseworkprif.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@Entity
public class ServiceReport {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;
    private LocalDateTime actualStart;
    private LocalDateTime actualEnd;
    @Column(length = 2000)
    private String actionsDescription;
    private boolean wasFed;
    private double distanceWalkedKm;

    @OneToMany(mappedBy = "report", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<ReportPhoto> photos = new ArrayList<>();

    @OneToMany(mappedBy = "report", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<Incident> incidents = new ArrayList<>();

    public void addPhoto(ReportPhoto photo) {
        photos.add(photo);
        photo.setReport(this);
    }

    public void removePhoto(ReportPhoto photo) {
        photos.remove(photo);
        photo.setReport(null);
    }

    public void addIncident(Incident incident) {
        incidents.add(incident);
        incident.setReport(this);
    }

    public void removeIncident(Incident incident) {
        incidents.remove(incident);
        incident.setReport(null);
    }

    @Override
    public String toString() {
        return "Report " + (actualStart == null ? "(no start)" : actualStart.toString());
    }
}
