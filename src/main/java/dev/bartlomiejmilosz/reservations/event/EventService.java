package dev.bartlomiejmilosz.reservations.event;

import dev.bartlomiejmilosz.reservations.persistence.OracleConstraint;
import dev.bartlomiejmilosz.reservations.seat.SeatRepository;
import dev.bartlomiejmilosz.reservations.seat.SeatResponseDto;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
class EventService {
  private final EventRepository events;
  private final SeatRepository seats;

  EventService(EventRepository events, SeatRepository seats) {
    this.events = events;
    this.seats = seats;
  }

  List<EventResponseDto> listEvents() {
    return events.findAll();
  }

  List<SeatResponseDto> listAvailableSeats(long eventId) {
    if (events.findById(eventId).isEmpty()) {
      throw new ResponseStatusException(
          HttpStatus.NOT_FOUND, "Event %d does not exist.".formatted(eventId));
    }
    return seats.findAvailableForEvent(eventId);
  }

  @Transactional
  EventResponseDto createEvent(CreateEventRequestDto request) {
    long eventId;
    try {
      eventId = events.insert(request);
    } catch (DataIntegrityViolationException ex) {
      if (OracleConstraint.matches(ex, OracleConstraint.PARENT_KEY_NOT_FOUND, "FK_EVENT_VENUE")) {
        throw new ResponseStatusException(
            HttpStatus.UNPROCESSABLE_CONTENT,
            "Venue %d does not exist.".formatted(request.venueId()),
            ex);
      }
      throw ex;
    }
    if (events.assignVenueSeats(eventId, request.venueId()) == 0) {
      throw new ResponseStatusException(
          HttpStatus.UNPROCESSABLE_CONTENT,
          "Add at least one seat to the venue before creating an event.");
    }
    return events.findById(eventId).orElseThrow();
  }
}
