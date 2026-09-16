package coursework.prifs.model;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
public class Service {

    private boolean bIsActive;

    private double price;
    private LocalDateTime workingHours;
    private List<Employee> responsibleEmployee;

}
