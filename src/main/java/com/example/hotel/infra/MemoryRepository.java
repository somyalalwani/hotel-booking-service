package com.example.hotel.infra;
import com.example.hotel.port.Repository;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
public final class MemoryRepository<T> implements Repository<T> {

    private final Map<UUID,T> data = new ConcurrentHashMap<>();
    private final Function<T,UUID> identity;
    public MemoryRepository(Function<T,UUID> identity)
    { this.identity = identity; }

    public Optional<T> find(UUID id)
    { return Optional.ofNullable(data.get(id)); }

    public List<T> all()
    { return List.copyOf(data.values()); }

    public void save(T entity)
    { data.put(identity.apply(entity), entity); }
}
