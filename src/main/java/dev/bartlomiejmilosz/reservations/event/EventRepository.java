package dev.bartlomiejmilosz.reservations.event;

import java.util.List;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

interface EventRepository extends Repository<Event, Long> {
  @Query(
      value =
          """
          SELECT ID, VENUE_ID, NAME, STARTS_AT
          FROM EVENTS
          ORDER BY STARTS_AT ASC, ID ASC
          """,
      nativeQuery = true)
  List<Event> findAllEvents();

  Event save(Event event);
}
