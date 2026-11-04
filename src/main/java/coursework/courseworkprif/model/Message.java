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
public class Message {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;
    @Column(length = 2000)
    private String text;
    private LocalDateTime sentAt;
    private LocalDateTime readAt;
    private boolean isEdited;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private Reservation reservation;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private User sender;

    @PrePersist
    void onCreate() {
        if (sentAt == null) {
            sentAt = LocalDateTime.now();
        }
    }
}
