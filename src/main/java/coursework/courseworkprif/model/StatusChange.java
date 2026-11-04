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
public class StatusChange {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;
    @Enumerated(EnumType.STRING)
    private ReservationStatus oldStatus;
    @Enumerated(EnumType.STRING)
    private ReservationStatus newStatus;
    private LocalDateTime changedAt;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private Reservation reservation;
}
