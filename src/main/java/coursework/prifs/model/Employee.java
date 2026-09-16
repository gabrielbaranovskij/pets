package coursework.prifs.model;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class Employee extends User {

    private List<Review> employeeReview;


}
