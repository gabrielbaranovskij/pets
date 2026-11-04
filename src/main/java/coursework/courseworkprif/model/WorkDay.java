package coursework.courseworkprif.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@Entity
public class WorkDay {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;
    @Enumerated(EnumType.STRING)
    private DayOfWeek dayOfWeek;
    private LocalTime startTime;
    private LocalTime endTime;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private Caretaker caretaker;

    @OneToMany(mappedBy = "workDay", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<WorkBreak> breaks = new ArrayList<>();

    public void addBreak(WorkBreak workBreak) {
        breaks.add(workBreak);
        workBreak.setWorkDay(this);
    }

    public void removeBreak(WorkBreak workBreak) {
        breaks.remove(workBreak);
        workBreak.setWorkDay(null);
    }

    @Override
    public String toString() {
        return dayOfWeek + " " + startTime + "-" + endTime;
    }
}
