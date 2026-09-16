package coursework.prifs.model;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class Client extends User {

    private List<Pet> pets;

    private int bonusPoints;
    private PreferredContactMethod preferredContactMethod;
}
