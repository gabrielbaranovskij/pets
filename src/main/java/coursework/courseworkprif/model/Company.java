package coursework.courseworkprif.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@Entity
public class Company {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;
    private String name;
    private String companyCode;
    private String website;
    @Column(length = 2000)
    private String description;

    @OneToOne(cascade = CascadeType.ALL, orphanRemoval = true)
    private Address address;

    @OneToMany(mappedBy = "company", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<PetService> services = new ArrayList<>();

    @OneToMany(mappedBy = "company", fetch = FetchType.LAZY)
    private List<Caretaker> caretakers = new ArrayList<>();

    @OneToMany(mappedBy = "company", fetch = FetchType.LAZY)
    private List<CompanyManager> managers = new ArrayList<>();

    @OneToMany(mappedBy = "reviewedCompany", fetch = FetchType.LAZY)
    private List<Review> reviews = new ArrayList<>();

    @Transient
    public double getRating() {
        return Review.averageActive(reviews);
    }

    public void addService(PetService service) {
        services.add(service);
        service.setCompany(this);
    }

    public void removeService(PetService service) {
        services.remove(service);
        service.setCompany(null);
    }

    @Override
    public String toString() {
        return name;
    }
}
