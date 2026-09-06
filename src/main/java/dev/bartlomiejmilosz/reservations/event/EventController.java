package dev.bartlomiejmilosz.reservations.event;

import io.swagger.v3.oas.annotations.Operation;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/events")
class EventController {
  private final EventRepository events;

  EventController(EventRepository events) {
    this.events = events;
  }

  @Operation(summary = "List events by start time")
  @GetMapping
  List<EventSummary> list() {
    return events.findAllProjectedByOrderByStartsAtAscIdAsc();
  }
}
