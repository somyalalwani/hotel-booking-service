package com.example.hotel.domain;
import java.util.UUID;
public record Owner(UUID id, String name) {
    public Owner {
        if (id == null || name == null || name.isBlank())
            throw new IllegalArgumentException("Owner name required");
    }
}
