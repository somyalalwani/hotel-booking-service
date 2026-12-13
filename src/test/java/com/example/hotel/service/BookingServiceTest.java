package com.example.hotel.service;
import com.example.hotel.domain.*;
import com.example.hotel.infra.*;
import com.example.hotel.port.*;
import org.junit.jupiter.api.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;
class BookingServiceTest {
    private final Clock clock = Clock.fixed(Instant.parse("2030-01-01T00:00:00Z"), ZoneOffset.UTC);
    private final LocalDate day = LocalDate.of(2030, 1, 5);
    private final Repository<Property> properties = new MemoryRepository<>(Property::id);
    private final Repository<Booking> bookings = new MemoryRepository<>(Booking::id);

    private final Availability availability = new Availability(bookings);
    private final BookingService service =
            new BookingService(
                    properties,
                    bookings,
                    availability,
                    (b, d) -> b.total(),
                    List.of(
                            new MockPaymentMethod("CARD", true),
                            new MockPaymentMethod("DECLINED", false)),
                    clock);

    private RoomType room;
    private Property property;
    @BeforeEach void setup() { configure(1); }
    private void configure(int inventory) {
        room = new RoomType(UUID.randomUUID(), "Double", 2, inventory, new BigDecimal("1000"));
        property = new Property(UUID.randomUUID(), UUID.randomUUID(), "Hotel", "Bengaluru", "Central", 4, Set.of("WIFI"), List.of(room));
        properties.save(property);
    }
    private Booking book(int start, int end) { return service.book(property.id(), room.id(), "Guest", new DateRange(day.plusDays(start),day.plusDays(end)),2); }

    @Test
    void overlappingRejectedButAdjacentAllowed() {
        book(0, 2);

        assertThrows(IllegalStateException.class, () -> book(1, 3));

        assertNotNull(book(2, 4));
    }

    @Test
    void countsInventoryPerNight() {
        configure(2);

        book(0, 1);
        book(1, 2);

        assertNotNull(book(0, 2));
        assertThrows(IllegalStateException.class, () -> book(0, 2));
    }

    @Test void paymentFailureRetryAndCancellation() {
        var b = book(0,2);
        assertFalse(service.pay(b.id(),"DECLINED").success());
        assertEquals(Booking.Status.PENDING_PAYMENT, service.get(b.id()).status());
        var paid = service.pay(b.id(),"CARD").booking();
        assertEquals(Booking.Status.CONFIRMED, paid.status());
        assertEquals(paid, service.pay(b.id(),"CARD").booking());
        var cancelled = service.cancel(b.id());
        assertEquals(new BigDecimal("2000"), cancelled.refund());
        assertEquals(cancelled, service.cancel(b.id()));
        assertThrows(IllegalStateException.class, () -> service.pay(b.id(),"CARD"));
        assertNotNull(book(0,2));
    }
    @Test void discoveryReflectsHoldsAndRelease() {
        var search = new SearchService(properties, availability, List.of((p,r,c) -> p.city().equals(c.city())), clock);
        var criteria = new SearchService.Criteria("Bengaluru",null,new DateRange(day,day.plusDays(2)),2,null,null,null,Set.of());
        assertEquals(1, search.search(criteria).size());
        var b = book(0,2); assertTrue(search.search(criteria).isEmpty());
        assertEquals(BigDecimal.ZERO, service.cancel(b.id()).refund());
        assertEquals(1, search.search(criteria).size());
    }
    @Test void validatesDatesAndCapacity() {
        assertThrows(IllegalArgumentException.class, () -> new DateRange(day,day));
        assertThrows(IllegalArgumentException.class, () -> service.book(property.id(),room.id(),"Guest",new DateRange(day,day.plusDays(1)),3));
    }
    @Test void simultaneousBookingsCannotOversell() throws Exception {
        var pool = Executors.newFixedThreadPool(8);
        var start = new CountDownLatch(1);
        try {
            List<Future<Boolean>> futures = new ArrayList<>();
            for(int i=0;i<8;i++) futures.add(pool.submit(() -> { start.await(); try { book(0,2); return true; } catch(IllegalStateException e) { return false; } }));
            start.countDown(); int successes=0;
            for(var future:futures) if(future.get(5,TimeUnit.SECONDS)) successes++;
            assertEquals(1,successes);
        } finally { pool.shutdownNow(); }
    }
}
