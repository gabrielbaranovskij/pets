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
public class Reservation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private double price;
    @Enumerated(EnumType.STRING)
    private ReservationStatus status = ReservationStatus.PENDING;
    @Column(length = 2000)
    private String comment;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private PetOwner petOwner;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private Pet pet;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private PetService service;

    @ManyToOne(fetch = FetchType.LAZY)
    private Caretaker caretaker;

    @OneToMany(mappedBy = "reservation", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<StatusChange> statusChanges = new ArrayList<>();

    @OneToMany(mappedBy = "reservation", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<Message> messages = new ArrayList<>();

    @OneToOne(cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private ServiceReport report;

    @OneToMany(mappedBy = "reservation", fetch = FetchType.LAZY)
    private List<Review> reviews = new ArrayList<>();

    public void changeStatus(ReservationStatus newStatus) {
        StatusChange change = new StatusChange();
        change.setOldStatus(status);
        change.setNewStatus(newStatus);
        change.setChangedAt(LocalDateTime.now());
        change.setReservation(this);
        statusChanges.add(change);
        status = newStatus;
    }

    public void addMessage(Message message) {
        messages.add(message);
        message.setReservation(this);
    }

    public void removeMessage(Message message) {
        messages.remove(message);
        message.setReservation(null);
    }

    @Override
    public String toString() {
        return id + " " + status;
    }
}
