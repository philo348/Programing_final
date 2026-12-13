package hospital.storage;
import hospital.security.PasswordHash;

import hospital.users.*;
import java.io.IOException;
import java.util.*;

public final class UserFile {
    private UserFile() {}

    static Map<Integer, User> index(Collection<? extends User> users) throws IOException {
        Map<Integer, User> accounts = new LinkedHashMap<>();
        Set<String> names = new HashSet<>();
        for (User user : users) {
            if (accounts.put(user.getId(), user) != null)
                throw new IOException("Duplicate account ID " + user.getId());
            if (!names.add(user.getUsername().toLowerCase(Locale.ROOT)))
                throw new IOException("Duplicate username " + user.getUsername());
        }
        return accounts;
    }

    static byte[] save(Collection<User> users) throws IOException {
        Fields f = new Fields();
        f.put("count", users.size());
        int index = 0;
        for (User user : users) {
            String key = index++ + ".";
            f.put(key + "role", UserFactory.roleOf(user));
            f.put(key + "id", user.getId());
            f.put(key + "name", user.getName());
            f.put(key + "username", user.getUsername());
            f.put(key + "credential", user.encodedPassword());
        }
        return f.bytes();
    }

    static Map<Integer, User> load(Fields f) throws IOException {
        List<User> users = new ArrayList<>();
        int count = f.count("count");
        for (int i = 0; i < count; i++) {
            String key = i + ".";
            UserFactory factory = UserFactory.valueOf(f.get(key + "role"));
            users.add(factory.restoreUser(f.number(key + "id"), f.get(key + "name"),
                    f.get(key + "username"), PasswordHash.decode(f.get(key + "credential"))));
        }
        return index(users);
    }
}
