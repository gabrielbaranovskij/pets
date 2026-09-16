package coursework.prifs.model;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class Client extends User {

    private List<Pet> pets;

    private int bonusPoints;
    private PreferredContactMethod preferredContactMethod;
}
