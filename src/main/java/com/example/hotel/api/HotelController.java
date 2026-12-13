package com.example.hotel.api;
import com.example.hotel.domain.*;
import com.example.hotel.service.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.*;
@RestController
@RequestMapping("/api")
public class HotelController {

    private final CatalogService catalog;
    private final SearchService search;
    private final BookingService bookings;

    public HotelController(CatalogService catalog,
                           SearchService search,
                           BookingService bookings)
    {
        this.catalog = catalog;
        this.search = search;
        this.bookings = bookings;
    }

    public record OwnerRequest(String name) {}
    public record RoomRequest(String name,
                              int capacity,
                              int inventory,
                              BigDecimal nightlyRate) {}

    public record PropertyRequest(String name,
                                  String city,
                                  String locality,
                                  int stars,
                                  Set<String> amenities,
                                  List<RoomRequest> rooms) {}

    public record BookingRequest(UUID propertyId,
                                 UUID roomTypeId,
                                 String guest,
                                 LocalDate checkIn,
                                 LocalDate checkOut,
                                 int guests) {}

    public record PaymentRequest(String method) {}


    @PostMapping("/owners") @ResponseStatus(HttpStatus.CREATED)
    public Owner owner(@RequestBody OwnerRequest request) { return catalog.addOwner(request.name()); }


    @PostMapping("/owners/{ownerId}/properties")
    @ResponseStatus(HttpStatus.CREATED)
    public Property property(@PathVariable UUID ownerId,
                             @RequestBody PropertyRequest request) {

        if (request.rooms() == null
                || request.rooms().stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException("Rooms required");
        }

        List<RoomType> rooms = request.rooms().stream()
                .map(room -> new RoomType(
                        UUID.randomUUID(),
                        room.name(),
                        room.capacity(),
                        room.inventory(),
                        room.nightlyRate()))
                .toList();

        return catalog.addProperty(
                ownerId,
                request.name(),
                request.city(),
                request.locality(),
                request.stars(),
                request.amenities(),
                rooms);
    }


    @GetMapping("/properties")
    public List<SearchService.Result> discover(
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String locality,
            @RequestParam LocalDate checkIn,
            @RequestParam LocalDate checkOut,
            @RequestParam int guests,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) Integer minStars,
            @RequestParam(required = false) Set<String> amenities) {

        var criteria = new SearchService.Criteria(
                city, locality,
                new DateRange(checkIn, checkOut),
                guests, minPrice, maxPrice,
                minStars, amenities);

        return search.search(criteria);
    }

    @PostMapping("/bookings") @ResponseStatus(HttpStatus.CREATED)
    public Booking book(@RequestBody BookingRequest r) {
        if (r.propertyId()==null || r.roomTypeId()==null) throw new IllegalArgumentException("Property and room type required");
        return bookings.book(r.propertyId(), r.roomTypeId(), r.guest(), new DateRange(r.checkIn(), r.checkOut()), r.guests());
    }


    @GetMapping("/bookings/{id}")
    public Booking get(@PathVariable UUID id)
    { return bookings.get(id); }

    @PostMapping("/bookings/{id}/payments")
    public BookingService.PaymentResult pay(@PathVariable UUID id, @RequestBody PaymentRequest r)
    { return bookings.pay(id, r.method()); }


    @PostMapping("/bookings/{id}/cancel") public Booking cancel(@PathVariable UUID id)
    { return bookings.cancel(id); }
}
