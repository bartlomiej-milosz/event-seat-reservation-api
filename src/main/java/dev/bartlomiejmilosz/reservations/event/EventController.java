package dev.bartlomiejmilosz.reservations.event;

import dev.bartlomiejmilosz.reservations.seat.SeatResponseDto;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/events")
class EventController {
  private final EventService service;

  EventController(EventService service) {
    this.service = service;
  }

  @Operation(summary = "List events by start time")
  @GetMapping
  List<EventResponseDto> listEvents() {
    return service.listEvents();
  }

  @Operation(
      summary = "Create an event with all seats currently at its venue",
      description =
          "Create the venue, its sectors and at least one physical seat first. Seats added after this request are available for future events.")
  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  EventResponseDto createEvent(@Valid @RequestBody CreateEventRequestDto request) {
    return service.createEvent(request);
  }

  @Operation(summary = "List seats available for this event")
  @GetMapping("/{eventId}/seats")
  List<SeatResponseDto> listAvailableSeats(@PathVariable long eventId) {
    return service.listAvailableSeats(eventId);
  }
}
