package dev.bartlomiejmilosz.reservations.seat;

import dev.bartlomiejmilosz.reservations.persistence.GeneratedIdInsert;
import jakarta.persistence.EntityManager;
import java.util.List;
import org.hibernate.Session;
import org.springframework.stereotype.Repository;

@Repository
public class SeatRepository {
  private final EntityManager entityManager;

  SeatRepository(EntityManager entityManager) {
    this.entityManager = entityManager;
  }

  List<SeatResponseDto> findByVenue(long venueId) {
    return entityManager
        .unwrap(Session.class)
        .createNativeQuery(
            """
            SELECT id, venue_id, sector_code, row_label, seat_number
            FROM seats
            WHERE venue_id = :venueId
            ORDER BY sector_code, row_label, seat_number
            """,
            Seat.class)
        .setParameter("venueId", venueId)
        .getResultList()
        .stream()
        .map(Seat::toResponseDto)
        .toList();
  }

  public List<SeatResponseDto> findAvailableForEvent(long eventId) {
    return entityManager
        .unwrap(Session.class)
        .createNativeQuery(
            """
            SELECT s.id, s.venue_id, s.sector_code, s.row_label, s.seat_number
            FROM event_seats es
            JOIN seats s ON s.id = es.seat_id
            WHERE es.event_id = :eventId
              AND NOT EXISTS (
                SELECT 1 FROM reservation_items ri
                WHERE ri.event_id = es.event_id
                  AND ri.seat_id = es.seat_id
                  AND ri.released_at IS NULL
              )
            ORDER BY s.sector_code, s.row_label, s.seat_number
            """,
            Seat.class)
        .setParameter("eventId", eventId)
        .getResultList()
        .stream()
        .map(Seat::toResponseDto)
        .toList();
  }

  long insert(long venueId, CreateSeatRequestDto request) {
    return GeneratedIdInsert.execute(
        entityManager,
        """
        INSERT INTO seats (venue_id, sector_code, row_label, seat_number)
        VALUES (?, ?, ?, ?)
        """,
        statement -> {
          statement.setLong(1, venueId);
          statement.setString(2, request.sectorCode());
          statement.setString(3, request.rowLabel());
          statement.setInt(4, request.seatNumber());
        });
  }
}
