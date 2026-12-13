package com.example.hotel.domain;
import java.math.BigDecimal;
import java.util.UUID;
public record RoomType(UUID id,
                       String name,
                       int capacity,
                       int inventory,
                       BigDecimal nightlyRate) {
    public RoomType {
        if (id == null || name == null || name.isBlank() || capacity < 1 || inventory < 1 ||
                nightlyRate == null || nightlyRate.signum() <= 0 || nightlyRate.stripTrailingZeros().scale() > 2)
            throw new IllegalArgumentException("Invalid room type");
    }
}
