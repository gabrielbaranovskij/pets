package coursework.courseworkprif.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@Entity
public class Incident {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;
    @Column(length = 2000)
    private String description;
    @Enumerated(EnumType.STRING)
    private IncidentStatus status = IncidentStatus.CREATED;
    private LocalDateTime regDate;
    private LocalDateTime dateChanged;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private ServiceReport report;

    @PrePersist
    void onCreate() {
        regDate = LocalDateTime.now();
        dateChanged = regDate;
    }

    @PreUpdate
    void onUpdate() {
        dateChanged = LocalDateTime.now();
    }
}
