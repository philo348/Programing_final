package hospital.storage;

import services.Repository;

import java.util.*;

// Live identities within one session. The entire session is committed together.
public final class ListRepository<T> implements Repository<T> {
    private final List<T> data;

    public ListRepository(List<T> data) {
        this.data = data;
    }

    public synchronized List<T> findAll() {
        return new ArrayList<>(data);
    }

    public synchronized void save(T value) {
        data.add(Objects.requireNonNull(value));
    }

    public synchronized void update(T value) {
        if (!data.contains(value)) throw new IllegalArgumentException("Unknown record.");
    }
}
