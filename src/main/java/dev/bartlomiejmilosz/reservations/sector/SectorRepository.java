package dev.bartlomiejmilosz.reservations.sector;

import jakarta.persistence.EntityManager;
import java.util.List;
import org.hibernate.Session;
import org.springframework.stereotype.Repository;

@Repository
class SectorRepository {
  private final EntityManager entityManager;

  SectorRepository(EntityManager entityManager) {
    this.entityManager = entityManager;
  }

  List<SectorResponseDto> findByVenue(long venueId) {
    return entityManager
        .unwrap(Session.class)
        .createNativeQuery(
            """
            SELECT code FROM sectors
            WHERE venue_id = :venueId
            ORDER BY code
            """,
            String.class)
        .setParameter("venueId", venueId)
        .getResultList()
        .stream()
        .map(code -> new SectorResponseDto(venueId, code))
        .toList();
  }

  void insert(long venueId, String code) {
    entityManager
        .createNativeQuery("INSERT INTO sectors (venue_id, code) VALUES (:venueId, :code)")
        .setParameter("venueId", venueId)
        .setParameter("code", code)
        .executeUpdate();
  }
}
