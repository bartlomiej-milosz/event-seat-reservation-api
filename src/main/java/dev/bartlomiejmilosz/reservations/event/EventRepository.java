package dev.bartlomiejmilosz.reservations.event;

import dev.bartlomiejmilosz.reservations.persistence.GeneratedIdInsert;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.Optional;
import org.hibernate.Session;
import org.springframework.stereotype.Repository;

@Repository
class EventRepository {
  private final EntityManager entityManager;

  EventRepository(EntityManager entityManager) {
    this.entityManager = entityManager;
  }

  List<EventResponseDto> findAll() {
    return entityManager
        .unwrap(Session.class)
        .createNativeQuery(
            """
            SELECT id, venue_id, name, starts_at
            FROM events
            ORDER BY starts_at, id
            """,
            Event.class)
        .getResultList()
        .stream()
        .map(Event::toResponseDto)
        .toList();
  }

  Optional<EventResponseDto> findById(long eventId) {
    return entityManager
        .unwrap(Session.class)
        .createNativeQuery(
            """
            SELECT id, venue_id, name, starts_at
            FROM events WHERE id = :eventId
            """,
            Event.class)
        .setParameter("eventId", eventId)
        .uniqueResultOptional()
        .map(Event::toResponseDto);
  }

  long insert(CreateEventRequestDto request) {
    return GeneratedIdInsert.execute(
        entityManager,
        """
        INSERT INTO events (venue_id, name, starts_at)
        VALUES (?, ?, ?)
        """,
        statement -> {
          statement.setLong(1, request.venueId());
          statement.setString(2, request.name());
          statement.setObject(3, request.startsAt());
        });
  }

  int assignVenueSeats(long eventId, long venueId) {
    return entityManager
        .createNativeQuery(
            """
            INSERT INTO event_seats (event_id, seat_id, venue_id)
            SELECT :eventId, id, venue_id FROM seats
            WHERE venue_id = :venueId
            """)
        .setParameter("eventId", eventId)
        .setParameter("venueId", venueId)
        .executeUpdate();
  }
}
