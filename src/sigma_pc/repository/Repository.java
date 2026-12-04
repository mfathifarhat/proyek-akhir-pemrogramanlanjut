package sigma_pc.repository;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import sigma_pc.exception.InvalidInputException;

/** Penyimpanan generik berbasis Map<String,T>: pencarian cepat berdasarkan id dan id otomatis unik. */
public class Repository<T> {
    private final Map<String, T> items = new LinkedHashMap<>();

    public void add(String id, T item) {
        if (items.containsKey(id)) throw new InvalidInputException("ID " + id + " sudah dipakai");
        items.put(id, item);
    }

    public Optional<T> findById(String id) {
        return Optional.ofNullable(items.get(id));
    }

    public List<T> getAll() {
        return new ArrayList<>(items.values());
    }

    public boolean remove(String id) {
        return items.remove(id) != null;
    }

    public int size() {
        return items.size();
    }
}
