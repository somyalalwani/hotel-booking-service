package com.example.hotel.port;
import com.example.hotel.domain.Booking;
import java.math.BigDecimal;
import java.time.LocalDate;
public interface CancellationPolicy {
    BigDecimal refund(Booking booking, LocalDate today);
}
