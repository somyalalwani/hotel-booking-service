package com.example.hotel.service;

import com.example.hotel.domain.*;
import com.example.hotel.port.Repository;

import java.time.LocalDate;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

public final class Availability {

    private final Repository<Booking> bookings;

    private final ConcurrentHashMap<UUID, Object> locks =
            new ConcurrentHashMap<>();

    public Availability(Repository<Booking> bookings) {
        this.bookings = bookings;
    }

    public <T> T within(UUID roomId, Supplier<T> action) {
        synchronized (locks.computeIfAbsent(
                roomId, id -> new Object())) {
            return action.get();
        }
    }

    public boolean available(RoomType room, DateRange stay) {
        var activeBookings = bookings.all().stream()
                .filter(b -> b.roomTypeId().equals(room.id()))
                .filter(Booking::holdsInventory)
                .toList();

        for (LocalDate date = stay.checkIn();
             date.isBefore(stay.checkOut());
             date = date.plusDays(1)) {

            int bookedRooms = 0;

            for (Booking booking : activeBookings) {
                if (booking.stay().contains(date)) {
                    bookedRooms++;
                }
            }

            if (bookedRooms >= room.inventory()) {
                return false;
            }
        }

        return true;
    }
}