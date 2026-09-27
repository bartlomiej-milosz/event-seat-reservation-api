package dev.bartlomiejmilosz.reservations.event;

import java.util.List;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class EventService {
  private static final int ORACLE_PARENT_KEY_NOT_FOUND = 2291;

  private final EventRepository eventRepository;

  EventService(EventRepository eventRepository) {
    this.eventRepository = eventRepository;
  }

  @Transactional(readOnly = true)
  List<EventResponse> getAllEvents() {
    return eventRepository.findAllEvents().stream().map(EventService::toResponse).toList();
  }

  @Transactional
  EventResponse createEvent(CreateEventRequest request) {
    Event event = new Event(request.venueId(), request.name(), request.startsAt());

    try {
      return toResponse(eventRepository.save(event));
    } catch (DataIntegrityViolationException exception) {
      // The venue is the only foreign key checked by the event insert.
      if (exception.getCause() instanceof ConstraintViolationException violation
          && violation.getErrorCode() == ORACLE_PARENT_KEY_NOT_FOUND) {
        throw new VenueNotFoundException(request.venueId(), exception);
      }
      throw exception;
    }
  }

  private static EventResponse toResponse(Event event) {
    return new EventResponse(
        event.getId(), event.getVenueId(), event.getName(), event.getStartsAt());
  }
}
