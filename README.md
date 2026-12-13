# Hotel Booking Service

A backend service for property onboarding, discovery, booking, payment and cancellation, built using Java 17, Spring Boot 3 and Maven.

## Getting Started

**Prerequisites:** JDK 17+ and Maven.

Run the tests:

```bash
mvn clean test
```

Start the application:

```bash
mvn spring-boot:run
```

The application runs at `http://localhost:8080`.

## API Endpoints

Base path: `/api`

| Method | Endpoint | Description |
|---|---|---|
| POST | `/owners` | Create an owner |
| POST | `/owners/{ownerId}/properties` | Add a property |
| GET | `/properties` | Search available properties |
| POST | `/bookings` | Create a booking |
| GET | `/bookings/{id}` | Get booking details |
| POST | `/bookings/{id}/payments` | Pay for a booking |
| POST | `/bookings/{id}/cancel` | Cancel a booking |

## Sample Requests

Use `Content-Type: application/json` for requests with a JSON body. Use the IDs returned by the respective APIs in subsequent requests.

### Create an Owner

`POST /api/owners`

```json
{
  "name": "Example Hotels"
}
```

### Add a Property

`POST /api/owners/{ownerId}/properties`

```json
{
  "name": "Central Hotel",
  "city": "Bengaluru",
  "locality": "Central",
  "stars": 4,
  "amenities": ["WIFI"],
  "rooms": [
    {
      "name": "Double",
      "capacity": 2,
      "inventory": 1,
      "nightlyRate": 2500
    }
  ]
}
```

### Search Properties

```http
GET /api/properties?city=Bengaluru&checkIn=2030-01-05&checkOut=2030-01-07&guests=2
```

Optional filters: `locality`, `minPrice`, `maxPrice`, `minStars`, `amenities`.

Only properties with eligible and available rooms are returned. Price filters apply to the nightly rate, and all requested amenities must match.

### Create a Booking

`POST /api/bookings`

```json
{
  "propertyId": "PROPERTY_UUID",
  "roomTypeId": "ROOM_UUID",
  "guest": "Guest One",
  "checkIn": "2030-01-05",
  "checkOut": "2030-01-07",
  "guests": 2
}
```

### Make a Payment

`POST /api/bookings/{id}/payments`

```json
{
  "method": "UPI"
}
```

Supported payment methods: `CARD`, `UPI` and `WALLET`.

### Cancel a Booking

`POST /api/bookings/{id}/cancel`

Cancels the booking, processes the applicable refund and releases the reserved inventory.

## Project Structure

| Package | Responsibility |
|---|---|
| `api` | REST endpoints and exception handling |
| `domain` | Entities, validation and state transitions |
| `service` | Business logic and availability management |
| `port` | Repository, payment and cancellation interfaces |
| `infra` | In-memory implementations and Spring configuration |

## Design Decisions

**Property ownership:** An owner can manage multiple properties. A standalone property follows the same onboarding flow as a hotel chain.

**Inventory management:** Inventory is maintained at the room-type level. Availability is checked for each night, with per-room-type synchronization to prevent concurrent double-booking without blocking unrelated room types.

**Booking lifecycle:** A booking starts in `PENDING_PAYMENT` and holds inventory. Successful payment moves it to `CONFIRMED`. Failed payments can be retried. Cancellation moves the booking to `CANCELLED` and releases inventory.

**Extensibility:** Payment methods, cancellation policies and search filters can be extended independently. Persistence is abstracted through repository interfaces.

**Idempotency:** Repeated successful payment requests using the same method and repeated cancellation requests do not trigger duplicate charges or refunds within the running application.

## Assumptions

- One booking reserves one room for the entire stay.
- Check-in is inclusive and check-out is exclusive.
- Dates are evaluated using UTC, with a maximum stay of 365 nights.
- Prices are in INR, excluding taxes. The total is fixed at booking time.
- Paid bookings receive a full refund before the check-in date and no refund on the check-in date.
- Cancellation is not allowed after the check-in date.
- Payments and refunds are mocked.
- The application runs as a single instance using in-memory storage. Data is lost on restart.

## Testing

Unit tests cover:

- Availability and overlapping date ranges.
- Concurrent bookings and double-booking prevention.
- Payment success, failure and retry.
- Cancellation, refunds and inventory release.
- Search filters and input validation.

The core REST flows were also verified manually, including
property onboarding, discovery, booking, payment,
cancellation and inventory release.

## Future Improvements

- Automatic expiration of unpaid bookings.
- Persistent storage with transactional inventory management.
- Durable payment idempotency and payment reconciliation.
- Pagination and OpenAPI documentation.