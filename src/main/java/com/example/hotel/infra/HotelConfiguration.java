package com.example.hotel.infra;

import com.example.hotel.domain.Booking;
import com.example.hotel.domain.Owner;
import com.example.hotel.domain.Property;
import com.example.hotel.port.CancellationPolicy;
import com.example.hotel.port.PaymentMethod;
import com.example.hotel.port.Repository;
import com.example.hotel.service.Availability;
import com.example.hotel.service.BookingService;
import com.example.hotel.service.CatalogService;
import com.example.hotel.service.SearchService;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.math.BigDecimal;
import java.util.List;

@Configuration
public class HotelConfiguration {

    @Bean
    Repository<Owner> owners() {
        return new MemoryRepository<>(Owner::id);
    }

    @Bean
    Repository<Property> properties() {
        return new MemoryRepository<>(Property::id);
    }

    @Bean
    Repository<Booking> bookings() {
        return new MemoryRepository<>(Booking::id);
    }

    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    Availability availability(Repository<Booking> bookings) {
        return new Availability(bookings);
    }

    @Bean
    CancellationPolicy cancellation() {
        return (booking, today) ->
                today.isBefore(booking.stay().checkIn())
                        ? booking.total() : BigDecimal.ZERO;
    }

    @Bean
    PaymentMethod card() {
        return new MockPaymentMethod("CARD", true);
    }

    @Bean
    PaymentMethod upi() {
        return new MockPaymentMethod("UPI", true);
    }

    @Bean
    PaymentMethod wallet() {
        return new MockPaymentMethod("WALLET", true);
    }

    @Bean
    SearchService.Filter locationFilter() {
        return (property, room, criteria) ->
                (criteria.city() == null
                        || property.city().equalsIgnoreCase(criteria.city()))
                        && (criteria.locality() == null
                        || property.locality().equalsIgnoreCase(criteria.locality()));
    }

    @Bean
    SearchService.Filter priceFilter() {
        return (property, room, criteria) ->
                (criteria.minPrice() == null
                        || room.nightlyRate().compareTo(criteria.minPrice()) >= 0)
                        && (criteria.maxPrice() == null
                        || room.nightlyRate().compareTo(criteria.maxPrice()) <= 0);
    }

    @Bean
    SearchService.Filter amenityFilter() {
        return (property, room, criteria) ->
                property.amenities().containsAll(criteria.amenities());
    }

    @Bean
    SearchService.Filter starFilter() {
        return (property, room, criteria) ->
                criteria.minStars() == null
                        || property.stars() >= criteria.minStars();
    }

    @Bean
    CatalogService catalog(Repository<Owner> owners,
                           Repository<Property> properties) {
        return new CatalogService(owners, properties);
    }

    @Bean
    SearchService search(Repository<Property> properties,
                         Availability availability,
                         List<SearchService.Filter> filters,
                         Clock clock) {
        return new SearchService(properties, availability, filters, clock);
    }

    @Bean
    BookingService bookingService(Repository<Property> properties,
                                  Repository<Booking> bookings,
                                  Availability availability,
                                  CancellationPolicy cancellation,
                                  List<PaymentMethod> methods,
                                  Clock clock) {
        return new BookingService(
                properties, bookings, availability,
                cancellation, methods, clock);
    }
}