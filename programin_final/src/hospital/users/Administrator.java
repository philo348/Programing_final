package hospital.users;

public final class Administrator extends User {
    Administrator(int id, String name, String username, hospital.security.PasswordHash password) {
        super(id, name, username, password);
    }
}
