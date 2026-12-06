package sigmapc.repo;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Penyimpanan generik berbasis Map untuk entitas ber-ID unik. */
public class Repository<T> {
    private final Map<String, T> items = new LinkedHashMap<>();

    public void add(String id, T item) {
        items.put(id, item);
    }

    public T findById(String id) {
        return items.get(id);
    }

    public List<T> getAll() {
        return new ArrayList<>(items.values());
    }

    public T remove(String id) {
        return items.remove(id);
    }
}
