package com.example.hotel.service;

import com.example.hotel.domain.*;
import com.example.hotel.port.Repository;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.*;

public final class SearchService {

    @FunctionalInterface
    public interface Filter {
        boolean matches(Property property,
                        RoomType room,
                        Criteria criteria);
    }

    public record Criteria(
            String city,
            String locality,
            DateRange stay,
            int guests,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            Integer minStars,
            Set<String> amenities) {

        public Criteria {
            if (stay == null || guests < 1
                    || (minPrice != null && minPrice.signum() < 0)
                    || (maxPrice != null && maxPrice.signum() < 0)
                    || (minPrice != null && maxPrice != null
                    && minPrice.compareTo(maxPrice) > 0)
                    || (minStars != null
                    && (minStars < 1 || minStars > 5))) {
                throw new IllegalArgumentException(
                        "Invalid search criteria");
            }

            amenities = amenities == null
                    ? Set.of()
                    : Set.copyOf(amenities);
        }
    }

    public record Result(
            Property property,
            List<RoomType> availableRooms) {}

    private final Repository<Property> properties;
    private final Availability availability;
    private final List<Filter> filters;
    private final Clock clock;

    public SearchService(
            Repository<Property> properties,
            Availability availability,
            List<Filter> filters,
            Clock clock) {

        this.properties = properties;
        this.availability = availability;
        this.filters = List.copyOf(filters);
        this.clock = clock;
    }

    public List<Result> search(Criteria criteria) {

        if (criteria.stay().checkIn().isBefore(LocalDate.now(clock))) {
            throw new IllegalArgumentException("Check-in cannot be in the past");
        }

        List<Result> results = new ArrayList<>();

        for (Property property : properties.all()) {
            List<RoomType> availableRooms = new ArrayList<>();

            for (RoomType room : property.rooms()) {
                if (room.capacity() < criteria.guests()) {
                    continue;
                }

                boolean matches = filters.stream()
                        .allMatch(filter -> filter.matches(property, room, criteria));

                if (!matches) {
                    continue;
                }

                boolean available = availability.within(
                        room.id(),
                        () -> availability.available(room, criteria.stay()));

                if (available) {
                    availableRooms.add(room);
                }
            }

            if (!availableRooms.isEmpty()) {
                results.add(new Result(property, availableRooms));
            }
        }

        return results;
    }
}