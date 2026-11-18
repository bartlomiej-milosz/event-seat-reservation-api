package dev.bartlomiejmilosz.reservations.event;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import dev.bartlomiejmilosz.reservations.seat.SeatRepository;
import java.time.OffsetDateTime;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

class EventServiceTest {
  private final EventRepository events = mock(EventRepository.class);
  private final SeatRepository seats = mock(SeatRepository.class);
  private final EventService service = new EventService(events, seats);
  private final CreateEventRequestDto request =
      new CreateEventRequestDto(4L, "Gala", OffsetDateTime.now().plusDays(1));

  @Test
  void returnsTheStoredEventAfterAssigningTheVenuesSeats() {
    var stored = new EventResponseDto(7L, 4L, "Gala", request.startsAt());
    when(events.insert(request)).thenReturn(7L);
    when(events.assignVenueSeats(7L, 4L)).thenReturn(3);
    when(events.findById(7L)).thenReturn(Optional.of(stored));
    assertThat(service.createEvent(request)).isEqualTo(stored);
  }

  @Test
  void rejectsAnEmptySnapshot() {
    when(events.insert(request)).thenReturn(7L);
    when(events.assignVenueSeats(7L, 4L)).thenReturn(0);
    assertThatThrownBy(() -> service.createEvent(request))
        .isInstanceOfSatisfying(
            ResponseStatusException.class,
            error -> assertThat(error.getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT));
    verify(events, never()).findById(7L);
  }

  @Test
  void unrelatedIntegrityErrorIsPropagatedAndStopsSeatAssignment() {
    var failure = new DataIntegrityViolationException("unexpected constraint");
    when(events.insert(request)).thenThrow(failure);
    assertThatThrownBy(() -> service.createEvent(request)).isSameAs(failure);
    verify(events, never()).assignVenueSeats(anyLong(), anyLong());
  }

  @Test
  void missingEventStopsAvailabilityLookup() {
    when(events.findById(7L)).thenReturn(Optional.empty());
    assertThatThrownBy(() -> service.listAvailableSeats(7L))
        .isInstanceOfSatisfying(
            ResponseStatusException.class,
            error -> assertThat(error.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
    verifyNoInteractions(seats);
  }
}
