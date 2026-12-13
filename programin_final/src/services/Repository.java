package services;

import java.util.List;

// Session repository contract. ListRepository preserves shared object identities.
public interface Repository<T> {
    List<T> findAll();
    void save(T value);
    void update(T value);
}
