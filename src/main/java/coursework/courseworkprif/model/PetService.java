package coursework.courseworkprif.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Getter
@Setter
@NoArgsConstructor
@Entity
public class PetService {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;
    private String title;
    @Column(length = 2000)
    private String description;
    @Enumerated(EnumType.STRING)
    private ServiceType serviceType;
    @Enumerated(EnumType.STRING)
    private ServiceLocation location;
    private double price;
    private int durationMinutes;

    @ElementCollection(fetch = FetchType.EAGER)
    @Enumerated(EnumType.STRING)
    private Set<PetSpecies> allowedSpecies = new HashSet<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @Enumerated(EnumType.STRING)
    private Set<PetSize> allowedSizes = new HashSet<>();

    private boolean isActive = true;
    private boolean temporarilyUnavailable;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private Company company;

    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(name = "pet_service_caretaker",
            joinColumns = @JoinColumn(name = "service_id"),
            inverseJoinColumns = @JoinColumn(name = "caretaker_id"))
    private List<Caretaker> caretakers = new ArrayList<>();

    @OneToMany(mappedBy = "service", fetch = FetchType.LAZY)
    private List<Reservation> reservations = new ArrayList<>();

    @Override
    public String toString() {
        return title;
    }
}
