package com.example.hotel.service;

import com.example.hotel.domain.Booking;
import com.example.hotel.domain.DateRange;
import com.example.hotel.domain.Property;
import com.example.hotel.port.CancellationPolicy;
import com.example.hotel.port.PaymentMethod;
import com.example.hotel.port.Repository;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.*;

public final class BookingService {
    private final Repository<Property> properties;
    private final Repository<Booking> bookings;
    private final Availability availability;
    private final CancellationPolicy cancellation;
    private final Map<String, PaymentMethod> methods = new HashMap<>();
    private final Clock clock;

    public BookingService(
            Repository<Property> properties,
            Repository<Booking> bookings,
            Availability availability,
            CancellationPolicy cancellation,
            List<PaymentMethod> paymentMethods,
            Clock clock) {

        this.properties = properties;
        this.bookings = bookings;
        this.availability = availability;
        this.cancellation = cancellation;
        this.clock = clock;

        for (PaymentMethod method : paymentMethods) {
            if (methods.putIfAbsent(method.code(), method) != null) {
                throw new IllegalArgumentException(
                        "Duplicate payment method: " + method.code());
            }
        }
    }
    public Booking get(UUID id) {
        return
                bookings.find(id).orElseThrow(() -> new NoSuchElementException("Booking not found"));
    }

    public Booking book(UUID propertyId, UUID roomId,
                        String guest, DateRange stay, int guests) {

        if (stay.checkIn().isBefore(LocalDate.now(clock))) {
            throw new IllegalArgumentException("Check-in cannot be in the past");
        }

        Property property = properties.find(propertyId)
                .orElseThrow(() -> new NoSuchElementException("Property not found"));

        var room = property.room(roomId);

        if (guests < 1 || guests > room.capacity()) {
            throw new IllegalArgumentException("Invalid guest count");
        }

        return availability.within(roomId, () -> {
            if (!availability.available(room, stay)) {
                throw new IllegalStateException("Room unavailable");
            }

            BigDecimal total = room.nightlyRate()
                    .multiply(BigDecimal.valueOf(stay.nights()));

            Booking booking = Booking.pending(
                    propertyId, roomId, guest, stay, guests, total);

            bookings.save(booking);
            return booking;
        });
    }
    public record PaymentResult(Booking booking, boolean success) {}
    public PaymentResult pay(UUID id, String methodCode) {
        return availability.within(get(id).roomTypeId(), () -> {
            var booking = get(id);
            if (booking.status() == Booking.Status.CANCELLED) throw new IllegalStateException("Booking cancelled");
            if (booking.status() == Booking.Status.CONFIRMED) {
                if (!Objects.equals(booking.paymentMethod(), methodCode)) throw new IllegalStateException("Already paid with another method");
                return new PaymentResult(booking, true);
            }
            if (booking.stay().checkIn().isBefore(LocalDate.now(clock))) throw new IllegalStateException("Stay already started");
            var method = method(methodCode);
            var outcome = method.charge(id, booking.total());
            if (!outcome.success()) return new PaymentResult(booking, false);
            var confirmed = booking.confirm(method.code(), outcome.reference());
            bookings.save(confirmed);
            return new PaymentResult(confirmed, true);
        });
    }
    public Booking cancel(UUID id) {
        return availability.within(get(id).roomTypeId(), () -> {
            var booking = get(id);
            if (booking.status() == Booking.Status.CANCELLED) return booking;
            if (booking.stay().checkIn().isBefore(LocalDate.now(clock))) throw new IllegalStateException("Stay already started");
            var amount = booking.status() == Booking.Status.CONFIRMED ? cancellation.refund(booking, LocalDate.now(clock)) : BigDecimal.ZERO;
            var cancelled = booking.cancel(amount);
            if (amount.signum() > 0) method(booking.paymentMethod()).refund(booking.paymentReference(), amount);
            bookings.save(cancelled); return cancelled;
        });
    }
    private PaymentMethod method(String code) {
        PaymentMethod method = methods.get(code);

        if (method == null) {
            throw new IllegalArgumentException("Unsupported payment method");
        }

        return method;
    }
}
