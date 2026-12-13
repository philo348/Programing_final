package hospital.users;

public final class Receptionist extends User {
    Receptionist(int id, String name, String username, hospital.security.PasswordHash password) {
        super(id, name, username, password);
    }
}
