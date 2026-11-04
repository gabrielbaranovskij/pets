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
@Table(name = "users")
@Inheritance(strategy = InheritanceType.JOINED)
public abstract class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;
    @Column(unique = true, nullable = false)
    private String username;
    private String passwordHash;
    private String name;
    private String surname;
    private String email;
    private String phone;
    private boolean isBlocked;
    private LocalDateTime dateCreated;
    private LocalDateTime dateModified;

    @OneToMany(mappedBy = "reviewedUser", fetch = FetchType.LAZY)
    private List<Review> reviewsReceived = new ArrayList<>();

    @PrePersist
    void onCreate() {
        dateCreated = LocalDateTime.now();
        dateModified = dateCreated;
    }

    @PreUpdate
    void onUpdate() {
        dateModified = LocalDateTime.now();
    }

    @Override
    public String toString() {
        return username + " " + name;
    }
}
