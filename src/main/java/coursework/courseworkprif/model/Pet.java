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
public class Pet {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;
    private String name;
    @Enumerated(EnumType.STRING)
    private PetSpecies species;
    @Enumerated(EnumType.STRING)
    private PetSize size;
    private String breed;
    private LocalDate birthDate;
    @Column(length = 2000)
    private String notes;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private PetOwner owner;

    @OneToMany(mappedBy = "pet", fetch = FetchType.LAZY)
    private List<Reservation> reservations = new ArrayList<>();

    @Override
    public String toString() {
        return name;
    }
}
