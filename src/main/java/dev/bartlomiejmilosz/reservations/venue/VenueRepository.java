package dev.bartlomiejmilosz.reservations.venue;

import dev.bartlomiejmilosz.reservations.persistence.GeneratedIdInsert;
import jakarta.persistence.EntityManager;
import java.util.List;
import org.hibernate.Session;
import org.springframework.stereotype.Repository;

@Repository
class VenueRepository {
  private final EntityManager entityManager;

  VenueRepository(EntityManager entityManager) {
    this.entityManager = entityManager;
  }

  List<VenueResponseDto> findAll() {
    return entityManager
        .unwrap(Session.class)
        .createNativeQuery(
            """
            SELECT id, name, city
            FROM venues
            ORDER BY city, name, id
            """,
            Venue.class)
        .getResultList()
        .stream()
        .map(Venue::toResponseDto)
        .toList();
  }

  boolean exists(long venueId) {
    return !entityManager
        .createNativeQuery("SELECT id FROM venues WHERE id = :venueId")
        .setParameter("venueId", venueId)
        .getResultList()
        .isEmpty();
  }

  long insert(CreateVenueRequestDto request) {
    return GeneratedIdInsert.execute(
        entityManager,
        "INSERT INTO venues (name, city) VALUES (?, ?)",
        statement -> {
          statement.setString(1, request.name());
          statement.setString(2, request.city());
        });
  }
}
