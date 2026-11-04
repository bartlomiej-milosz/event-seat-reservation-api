package dev.bartlomiejmilosz.reservations.event;

import java.util.List;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

interface EventRepository extends Repository<Event, Long> {
  @Query(
      value =
          """
          SELECT id, venue_id, name, starts_at
          FROM events
          ORDER BY starts_at ASC, id ASC
          """,
      nativeQuery = true)
  List<Event> findAllEvents();

  Event save(Event event);
}
