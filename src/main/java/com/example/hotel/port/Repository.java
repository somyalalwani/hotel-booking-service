package com.example.hotel.port;
import java.util.*;
public interface Repository<T> {
    Optional<T> find(UUID id);
    List<T> all();
    void save(T entity);
}
