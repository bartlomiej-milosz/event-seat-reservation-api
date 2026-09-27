package dev.bartlomiejmilosz.reservations.event;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/events")
class EventController {
  private final EventService eventService;

  EventController(EventService eventService) {
    this.eventService = eventService;
  }

  @Operation(summary = "List events by start time")
  @GetMapping
  @ResponseStatus(HttpStatus.OK)
  List<EventResponse> listEvents() {
    return eventService.getAllEvents();
  }

  @Operation(summary = "Create an event")
  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  EventResponse createEvent(@Valid @RequestBody CreateEventRequest request) {
    return eventService.createEvent(request);
  }

  @ExceptionHandler(VenueNotFoundException.class)
  ProblemDetail handleVenueNotFound(VenueNotFoundException exception) {
    return ProblemDetail.forStatusAndDetail(
        HttpStatus.UNPROCESSABLE_CONTENT, exception.getMessage());
  }
}
