package com.example.hotel.port;
import java.math.BigDecimal;
import java.util.UUID;
public interface PaymentMethod {
    String code();
    record Outcome(boolean success, String reference) {}
    Outcome charge(UUID bookingId, BigDecimal amount);
    void refund(String reference, BigDecimal amount);
}
