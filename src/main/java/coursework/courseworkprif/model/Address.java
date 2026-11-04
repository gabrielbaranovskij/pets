package coursework.courseworkprif.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
public class Address {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;
    private String street;
    private String city;
    private String postalCode;
    private String country;
    private double latitude;
    private double longitude;

    @Override
    public String toString() {
        return (street == null ? "" : street + ", ") + (city == null ? "" : city);
    }
}
