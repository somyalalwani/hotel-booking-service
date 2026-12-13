package com.example.hotel.domain;
import java.math.BigDecimal;
import java.util.UUID;
public record Booking(UUID id,
                      UUID propertyId,
                      UUID roomTypeId,
                      String guest,
                      DateRange stay,
                      int guests,
                      BigDecimal total,
                      Status status,
                      String paymentMethod,
                      String paymentReference,
                      BigDecimal refund)
{
    public enum Status {
        PENDING_PAYMENT, CONFIRMED, CANCELLED
    }

    public static Booking pending(UUID property, UUID room, String guest, DateRange stay, int guests, BigDecimal total) {
        if (guest == null || guest.isBlank() || guests < 1)
            throw new IllegalArgumentException("Guest and positive guest count required");
        return new Booking(UUID.randomUUID(), property, room, guest, stay, guests, total, Status.PENDING_PAYMENT, null, null, BigDecimal.ZERO);
    }

    public boolean holdsInventory() { return status != Status.CANCELLED; }

    public Booking confirm(String method, String reference) {
        if (status != Status.PENDING_PAYMENT)
            throw new IllegalStateException("Booking is not awaiting payment");
        return new Booking(id, propertyId, roomTypeId, guest, stay, guests, total, Status.CONFIRMED, method, reference, BigDecimal.ZERO);
    }
    public Booking cancel(BigDecimal amount) {
        if (status == Status.CANCELLED) return this;
        if (amount.signum() < 0 || amount.compareTo(total) > 0 ||
                (status == Status.PENDING_PAYMENT && amount.signum() != 0))
            throw new IllegalArgumentException("Invalid refund");

        return new Booking(id, propertyId, roomTypeId, guest, stay, guests, total, Status.CANCELLED, paymentMethod, paymentReference, amount);
    }
}
