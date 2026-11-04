package coursework.courseworkprif.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@Entity
public class Caretaker extends User {
    private LocalDate employmentDate;
    @Column(length = 2000)
    private String bio;
    private int maxConcurrentPets;

    @ManyToOne(fetch = FetchType.LAZY)
    private Company company;

    @ManyToMany(mappedBy = "caretakers", fetch = FetchType.LAZY)
    private List<PetService> services = new ArrayList<>();

    @OneToMany(mappedBy = "caretaker", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<WorkDay> workDays = new ArrayList<>();

    @OneToMany(mappedBy = "caretaker", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<TimeOff> timeOffs = new ArrayList<>();

    @OneToMany(mappedBy = "caretaker", fetch = FetchType.LAZY)
    private List<Reservation> reservations = new ArrayList<>();

    @Transient
    public double getRating() {
        return Review.averageActive(getReviewsReceived());
    }

    public void addWorkDay(WorkDay workDay) {
        workDays.add(workDay);
        workDay.setCaretaker(this);
    }

    public void removeWorkDay(WorkDay workDay) {
        workDays.remove(workDay);
        workDay.setCaretaker(null);
    }

    public void addTimeOff(TimeOff timeOff) {
        timeOffs.add(timeOff);
        timeOff.setCaretaker(this);
    }

    public void removeTimeOff(TimeOff timeOff) {
        timeOffs.remove(timeOff);
        timeOff.setCaretaker(null);
    }
}
