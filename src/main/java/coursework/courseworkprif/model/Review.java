package coursework.courseworkprif.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.Collection;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"reservation_id", "author_id"}))
public class Review {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;
    private int rating;
    @Column(length = 2000)
    private String comment;
    private Integer petBehaviorRating;
    private boolean isActive = true;
    private LocalDateTime dateCreated;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private Reservation reservation;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private User author;

    @ManyToOne(fetch = FetchType.LAZY)
    private User reviewedUser;

    @ManyToOne(fetch = FetchType.LAZY)
    private Company reviewedCompany;

    @PrePersist
    void onCreate() {
        dateCreated = LocalDateTime.now();
    }

    public static double averageActive(Collection<Review> reviews) {
        return reviews.stream()
                .filter(Review::isActive)
                .mapToInt(Review::getRating)
                .average()
                .orElse(0);
    }
}
