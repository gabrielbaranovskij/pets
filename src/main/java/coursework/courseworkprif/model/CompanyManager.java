package coursework.courseworkprif.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
public class CompanyManager extends User {
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private Company company;
}
