package hospital.users;

public final class Pharmacist extends User {
    Pharmacist(int id, String name, String username, hospital.security.PasswordHash password) {
        super(id, name, username, password);
    }
}
