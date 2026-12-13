package com.example.hotel.domain;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
public record DateRange(LocalDate checkIn, LocalDate checkOut) {
    public DateRange {
        if (checkIn == null || checkOut == null || !checkIn.isBefore(checkOut) || ChronoUnit.DAYS.between(checkIn, checkOut) > 365)
            throw new IllegalArgumentException("Stay must be between 1 and 365 nights");
    }
    public long nights() { return ChronoUnit.DAYS.between(checkIn, checkOut); }
    public boolean contains(LocalDate day) { return !day.isBefore(checkIn) && day.isBefore(checkOut); }
}
