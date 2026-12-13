package com.example.hotel.infra;
import com.example.hotel.port.PaymentMethod;
import java.math.BigDecimal;
import java.util.UUID;
public record MockPaymentMethod(String code, boolean succeeds) implements PaymentMethod {

    public Outcome charge(UUID bookingId, BigDecimal amount)
    { return new Outcome(succeeds, succeeds ? code + "-" + bookingId : null); }
    public void refund(String reference, BigDecimal amount)
    { /* simulated successful refund */ }
}
