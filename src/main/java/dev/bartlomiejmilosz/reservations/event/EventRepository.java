package dev.bartlomiejmilosz.reservations.event;

import java.util.List;
import org.springframework.data.repository.Repository;

interface EventRepository extends Repository<Event, Long> {
  List<EventSummary> findAllProjectedByOrderByStartsAtAscIdAsc();
}
