package hospital.users;
import hospital.security.PasswordHash;

// Each enum constant overrides the factory method for one type of user.
public enum UserFactory {
    ADMINISTRATOR {
        @Override
        public User restoreUser(int id, String name, String username, PasswordHash password) {
            return new Administrator(id, name, username, password);
        }
    },
    RECEPTIONIST {
        @Override
        public User restoreUser(int id, String name, String username, PasswordHash password) {
            return new Receptionist(id, name, username, password);
        }
    },
    DOCTOR {
        @Override
        public User restoreUser(int id, String name, String username, PasswordHash password) {
            return new Doctor(id, name, username, password);
        }
    },
    PHARMACIST {
        @Override
        public User restoreUser(int id, String name, String username, PasswordHash password) {
            return new Pharmacist(id, name, username, password);
        }
    },
    ACCOUNTANT {
        @Override
        public User restoreUser(int id, String name, String username, PasswordHash password) {
            return new Accountant(id, name, username, password);
        }
    };

    public User createUser(int id, String name, String username, String password) {
        return restoreUser(id, name, username, PasswordHash.decode(PasswordHash.hashPassword(password)));
    }

    public static UserFactory roleOf(User user) {
        if (user instanceof Doctor) return DOCTOR;
        if (user instanceof Receptionist) return RECEPTIONIST;
        if (user instanceof Administrator) return ADMINISTRATOR;
        if (user instanceof Pharmacist) return PHARMACIST;
        if (user instanceof Accountant) return ACCOUNTANT;
        throw new IllegalArgumentException("Unknown role");
    }

    public abstract User restoreUser(int id, String name, String username, PasswordHash password);
}
