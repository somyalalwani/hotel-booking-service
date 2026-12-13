package com.example.hotel.domain;
import java.util.*;
public record Property(UUID id,
                       UUID ownerId,
                       String name,
                       String city,
                       String locality,
                       int stars,
                       Set<String> amenities,
                       List<RoomType> rooms)
{
    public Property {
        if (id == null || ownerId == null) {
            throw new IllegalArgumentException("Property and owner IDs required");
        }

        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Property name required");
        }

        if (city == null || city.isBlank()
                || locality == null || locality.isBlank()) {
            throw new IllegalArgumentException("City and locality required");
        }

        if (stars < 1 || stars > 5) {
            throw new IllegalArgumentException("Invalid star rating");
        }

        if (rooms == null || rooms.isEmpty()
                || rooms.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException("Rooms required");
        }

        if (amenities != null && amenities.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException("Invalid amenities");
        }

        amenities = amenities == null ? Set.of() : Set.copyOf(amenities);
        rooms = List.copyOf(rooms);

        if (rooms.stream().map(RoomType::id).distinct().count() != rooms.size()) {
            throw new IllegalArgumentException("Duplicate room type");
        }
    }
    public RoomType room(UUID roomId) {
        return rooms.stream()
                .filter(r -> r.id().equals(roomId))
                .findFirst()
                .orElseThrow(() -> new NoSuchElementException("Room type not found"));
    }
}
