package coursework.prifs.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
public class User {

    private UserRole userRole;
    private boolean bIsBlocked = false;

    protected boolean bIsActive;

    protected String name;
    protected String surname;
    protected String phone;

    protected UUID id;
    protected String email;
    protected String password; // BCrypt

}
