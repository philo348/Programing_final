package hospital.users;

import hospital.security.PasswordHash;

public abstract class User {

    private final int id;

    private String name;

    private String username;

    private String passwordHash;

    protected User(int id, String name,
                   String username, hospital.security.PasswordHash password) {

        if (id <= 0 ||
                name == null || name.isBlank() ||
                username == null || username.isBlank() ||
                password == null) {

            throw new IllegalArgumentException(
                    "Enter a positive ID and all user fields."
            );
        }

        this.id = id;

        this.name = name.strip();

        this.username = username.strip();

        this.passwordHash =
                password.encode();
    }

    public void revise(String name, String username, String newPassword) {
        if (name.isBlank() || username.isBlank()) throw new IllegalArgumentException("Name and username required.");
        if (!newPassword.isEmpty()) passwordHash = PasswordHash.hashPassword(newPassword);
        this.name = name.strip();
        this.username = username.strip();
    }

    public String encodedPassword() { return passwordHash; }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getUsername() {
        return username;
    }

    public boolean matchesPassword(String candidate) {

        return PasswordHash.verifyPassword(
                candidate, passwordHash
        );
    }
}