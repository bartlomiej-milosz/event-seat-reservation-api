# Event Seat Reservation API

A Java 25 and Oracle API for setting up venues, creating events and listing available numbered seats. The demo uses six historic boxing bouts at five arenas.

## Deployment

The [Linux deployment guide](deploy/README.md) covers the HTTPS catalog, separate Oracle credentials, image scanning, backups and recovery.

## Start locally

Install Docker with Compose v2, Make and OpenSSL. From the repository root:

```sh
make up
```

Open [Swagger UI](http://127.0.0.1:8080/docs) after the application starts. Oracle can take a moment on the first run. Use `make logs` to follow startup. Flyway creates the schema and Hibernate validates the mapped entities. Try `GET /api/events` to see an empty list.

Load the optional demo once per database, after the first application startup:

```sh
make demo
curl http://127.0.0.1:8080/api/events
```

The response lists six title bouts, including Mayweather vs. Pacquiao, Inoue vs. Nery and Fury vs. Usyk. The fight dates and venues are historical. The start times, seat assignments and reservations are fictional, with boxer names used as sample customers.

At Kingdom Arena, ringside seat A-12 is reserved for Fury vs. Usyk and available after release for Beterbiev vs. Bivol II. At the MGM Grand Garden Arena, ringside seat A-12 was released and rebooked together with A-13 for Mayweather vs. Pacquiao. `make down` stops the stack and preserves the data.

### Develop on the host

Use JDK 25. `make run` starts Oracle in Docker and runs Spring Boot with the Maven Wrapper on the host. To use your IDE, run `make db`, stop the Compose app if it is running, then launch `ReservationApplication` with this directory as the working directory.

`make init` generates a private, Git-ignored `.env` with separate random passwords. The local startup targets call it automatically. Keep the file with the database volume. Oracle sets the passwords when it initializes the volume. `ORACLE_PASSWORD` sets the initial password for Oracle's administrative accounts `SYS` and `SYSTEM`.

Flyway connects as `FLYWAY_APP` using `FLYWAY_APP_PASSWORD`. This user owns the eight application tables and the Flyway history table. Spring connects as `SPRING_APP` using `SPRING_APP_PASSWORD`. Migration V2 grants it read and write access to the eight application tables. An Oracle logon trigger sets its current schema to `FLYWAY_APP`, so queries such as `SELECT * FROM events` resolve to the owner's tables. When a later migration adds a table the app needs, include its grants in that migration.

Both published ports bind to loopback. To avoid a port conflict, edit `APP_PORT` or `DB_PORT` in `.env` before starting. In SQL Developer use host `127.0.0.1`, the configured database port (default `1521`), service `FREEPDB1`, and the `SPRING_APP` credentials. `make sql` opens SQL*Plus as the same user.

If you already initialized a volume with these two application accounts, rename the old keys in `.env` and preserve their values. Replace `DB_PASSWORD` with `SPRING_APP_PASSWORD`, `FLYWAY_PASSWORD` with `FLYWAY_APP_PASSWORD`, and `ORACLE_ADMIN_PASSWORD` with `ORACLE_PASSWORD`. Editing an applied migration changes its checksum, including when you only change identifier casing. Use a new versioned migration for schema changes. A one-time Flyway [repair](https://documentation.red-gate.com/flyway/reference/commands/repair) is appropriate for a formatting-only edit after you verify that the applied script and the current script describe the same schema.

## Create an event through the API

Use Swagger UI to send these requests in order. Replace `{venueId}` and `{eventId}` with the IDs returned by the corresponding POSTs. Choose a future start time with a UTC offset.

| Method | Path                            | Example request body                                                                             |
| ------ | ------------------------------- | ------------------------------------------------------------------------------------------------ |
| POST   | `/api/venues`                   | `{"name":"Boxing Arena","city":"Warsaw"}`                                                        |
| POST   | `/api/venues/{venueId}/sectors` | `{"code":"FLOOR"}`                                                                               |
| POST   | `/api/venues/{venueId}/seats`   | `{"sectorCode":"FLOOR","rowLabel":"A","seatNumber":12}`                                          |
| POST   | `/api/events`                   | `{"venueId":1,"name":"Boxing night","startsAt":"2030-06-15T20:00:00+02:00"}` (use your venue ID) |
| GET    | `/api/events/{eventId}/seats`   |                                                                                                  |

Each POST returns the created resource with status 201. Each of the four collection paths also supports GET. The venue seat list shows the physical layout. The event seat list shows assigned seats that have no active reservation item for that event.

Creating an event copies the venue's current seats into `event_seats` in the same transaction. An empty venue returns 422 and rolls back the event. Adding seats later affects future events. An existing event with every seat booked returns 200 with `[]`.

Errors use `application/problem+json`. Invalid fields return 400, an unknown venue or event in the path returns 404, a duplicate sector or seat location returns 409, and an unknown venue or sector in the request body returns 422.

## Following a request in the code

Each feature package groups its controller, service, repository and DTO records. For event creation, follow `EventController.createEvent` to `EventService.createEvent`, then read the two SQL inserts in `EventRepository`. The service owns the transaction. Repositories bind parameters to handwritten SQL. For inserts into identity tables, `GeneratedIdInsert` asks Oracle for the generated `ID` on the Hibernate session's JDBC connection.

## Database model

![Oracle database diagram showing the eight tables and their relationships for event seat reservations](schema/redgate_schema.svg)

[Oracle migration](src/main/resources/db/migration/V1__create_reservation_schema.sql) · [Optional demo data](demo/boxing-night.sql)

- A physical seat belongs to a sector. An event seat is identified by `(event_id, seat_id)`. Composite foreign keys ensure that a seat offered for an event belongs to its venue and that every reservation item belongs to the reservation's event.
- An item with `released_at IS NULL` holds the seat. An Oracle function-based unique index allows only one such item per event seat, including concurrent inserts. Released items stay in the history. Availability is derived from these rows.
- The application should insert one reservation and all requested items in one transaction. Cancellation should set `released_at` on all active items of the reservation in one transaction. This keeps the reservation and its places consistent without a separate availability flag.
- Flyway owns the DDL. Add a new versioned migration for later changes. `ddl-auto: validate` checks existing JPA mappings at startup.

Try this availability query in `make sql` after loading the demo:

```sql
SELECT e.name, s.row_label, s.seat_number
FROM event_seats es
JOIN events e ON e.id = es.event_id
JOIN seats s ON s.id = es.seat_id
WHERE NOT EXISTS (
    SELECT 1 FROM reservation_items ri
    WHERE ri.event_id = es.event_id
      AND ri.seat_id = es.seat_id
      AND ri.released_at IS NULL
)
ORDER BY e.starts_at, s.row_label, s.seat_number;
```

## Scope

The HTTP API covers venues, sectors, seats, events and seat availability. Booking rules are enforced by the Oracle schema and covered by integration tests. The API does not expose endpoints for creating or cancelling reservations.

## Tests and Git

| Command                 | Purpose                                                             |
| ----------------------- | ------------------------------------------------------------------- |
| `make`                  | List all local commands                                             |
| `make fmt`              | Apply Google Java Format through Spotless                           |
| `make test`             | Run JUnit service and MockMvc tests without Docker                  |
| `make verify`           | Check formatting, build the JAR, run all tests and enforce coverage |
| `make up` / `make down` | Start / stop the full local stack                                   |

`make verify` requires Docker and JDK 25. Testcontainers starts isolated Oracle Free databases and applies Flyway. The integration suites cover the HTTP catalog workflow and the database booking rules, including concurrent writes. JaCoCo combines unit and integration test coverage for the catalog and its persistence helpers. Verification requires at least 90% line coverage and 80% branch coverage. Open `target/site/jacoco/index.html` for the report. GitHub Actions runs Maven verification, scans the application image with Trivy and checks the HTTPS deployment on pushes and pull requests.

Use Conventional Commits with an English imperative subject, for example `feat: list available event seats`, `test: cover concurrent reservation requests`, or `fix: release all seats when cancelling a reservation`.
