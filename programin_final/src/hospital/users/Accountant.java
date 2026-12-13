package hospital.users;

public final class Accountant extends User {
    Accountant(int id, String name, String username, hospital.security.PasswordHash password) {
        super(id, name, username, password);
    }
}
