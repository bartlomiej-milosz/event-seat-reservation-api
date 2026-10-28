# Event Seat Reservation API

A local Java 25 starter for booking numbered seats at events. The included endpoint lists events from Oracle. The schema and tests establish the booking rules for the reservation endpoints you will implement. The demo uses six historic boxing bouts at five arenas.

## Start locally

Install Docker with Compose v2, Make and OpenSSL. From the repository root:

```sh
make up
```

Open [Swagger UI](http://127.0.0.1:8080/swagger-ui.html) after the application starts. Oracle can take a moment on the first run. Use `make logs` to follow startup. Flyway creates the schema and Hibernate validates the mapped entities. Try `GET /api/events` to see an empty list.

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

Flyway connects as `FLYWAY_APP` using `FLYWAY_APP_PASSWORD`. This user owns the eight application tables and the Flyway history table. Spring connects as `SPRING_APP` using `SPRING_APP_PASSWORD`. Migration V2 grants it read and write access to the eight application tables. An Oracle logon trigger sets its current schema to `FLYWAY_APP`, so queries such as `SELECT * FROM EVENTS` resolve to the owner's tables. When a later migration adds a table the app needs, include its grants in that migration.

Both published ports bind to loopback. To avoid a port conflict, edit `APP_PORT` or `DB_PORT` in `.env` before starting. In SQL Developer use host `127.0.0.1`, the configured database port (default `1521`), service `FREEPDB1`, and the `SPRING_APP` credentials. `make sql` opens SQL*Plus as the same user.

If you already initialized a volume with these two application accounts, rename the old keys in `.env` and preserve their values. Replace `DB_PASSWORD` with `SPRING_APP_PASSWORD`, `FLYWAY_PASSWORD` with `FLYWAY_APP_PASSWORD`, and `ORACLE_ADMIN_PASSWORD` with `ORACLE_PASSWORD`. The uppercase SQL in V1 and V2 has new checksums. For a database initialized with the earlier casing of the same scripts, verify that the applied scripts differ only in casing before running a one-time Flyway [repair](https://documentation.red-gate.com/flyway/reference/commands/repair) on that database.

## Database model

![Oracle database diagram showing the eight tables and their relationships for event seat reservations](schema/redgate_schema.svg)

[Oracle migration](src/main/resources/db/migration/V1__create_reservation_schema.sql) · [Redgate model import template](schema/redgate_sql_template.sql) · [Optional demo data](demo/boxing-night.sql)

- A physical seat belongs to a sector. An event seat is identified by `(event_id, seat_id)`. Composite foreign keys ensure that a seat offered for an event belongs to its venue and that every reservation item belongs to the reservation's event.
- An item with `released_at IS NULL` holds the seat. An Oracle function-based unique index allows only one such item per event seat, including concurrent inserts. Released items stay in the history. Availability is derived from these rows.
- The application should insert one reservation and all requested items in one transaction. Cancellation should set `released_at` on all active items of the reservation in one transaction. This keeps the reservation and its places consistent without a separate availability flag.
- Flyway owns the DDL. Add a new versioned migration for later changes. `ddl-auto: validate` checks existing JPA mappings at startup.

Try this availability query in `make sql` after loading the demo:

```sql
SELECT E.NAME, S.ROW_LABEL, S.SEAT_NUMBER
FROM EVENT_SEATS ES
JOIN EVENTS E ON E.ID = ES.EVENT_ID
JOIN SEATS S ON S.ID = ES.SEAT_ID
WHERE NOT EXISTS (
    SELECT 1 FROM RESERVATION_ITEMS RI
    WHERE RI.EVENT_ID = ES.EVENT_ID
      AND RI.SEAT_ID = ES.SEAT_ID
      AND RI.RELEASED_AT IS NULL
)
ORDER BY E.STARTS_AT, S.ROW_LABEL, S.SEAT_NUMBER;
```

## Next features to implement

1. `GET /api/events/{id}/seats` — return available seats. Start from the SQL above. Use JPA for ordinary persistence and an explicit query for this read if useful.
2. `POST /api/events/{id}/reservations` — accept a customer ID and a non-empty list of distinct seat IDs. Roll back the whole booking on a conflict. Translate the active-seat uniqueness violation into HTTP 409. Test two concurrent HTTP requests and a multi-seat booking with one unavailable seat.
3. `DELETE /api/reservations/{id}` — release the items, retain history, and make repeat cancellation safe. Check that the same physical seat at another event remains unaffected.

## Tests and Git

| Command                 | Purpose                                                                             |
| ----------------------- | ----------------------------------------------------------------------------------- |
| `make`                  | List all local commands                                                             |
| `make fmt`              | Apply Google Java Format through Spotless                                           |
| `make test`             | Run the JUnit/Mockito MVC test on the host                                          |
| `make verify`           | Check formatting, run unit tests, build the JAR and run the Oracle integration test |
| `make up` / `make down` | Start / stop the full local stack                                                   |

`make verify` requires Docker and JDK 25. Testcontainers starts its own Oracle Free database, applies Flyway and exercises competing inserts from separate connections, independent events and rebooking after release. GitHub Actions runs Maven verification and builds the local image on pushes and pull requests.

Use Conventional Commits with an English imperative subject, for example `feat: list available event seats`, `test: cover concurrent reservation requests`, or `fix: release all seats when cancelling a reservation`.
