package offtrack.repository;

import java.util.*;

public class InMemoryRepository<K, V> implements Repository<K, V> {
    private final Map<K, V> records = new LinkedHashMap<>();
    @Override public synchronized Optional<V> findById(K id) { return Optional.ofNullable(records.get(id)); }
    @Override public synchronized void save(K id, V value) { records.put(Objects.requireNonNull(id), Objects.requireNonNull(value)); }
    @Override public synchronized Collection<V> findAll() { return Collections.unmodifiableCollection(new ArrayList<>(records.values())); }
    @Override public synchronized boolean delete(K id) { return records.remove(id) != null; }
}
