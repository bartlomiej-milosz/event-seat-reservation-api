package dev.bartlomiejmilosz.reservations.seat;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import dev.bartlomiejmilosz.reservations.venue.VenueService;
import java.sql.SQLException;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

class SeatServiceTest {
  private final VenueService venues = mock(VenueService.class);
  private final SeatRepository seats = mock(SeatRepository.class);
  private final SeatService service = new SeatService(venues, seats);
  private final CreateSeatRequestDto request = new CreateSeatRequestDto("FLOOR", "A", 12);

  @Test
  void duplicateLocationReturnsConflict() {
    var failure =
        new DataIntegrityViolationException(
            "insert failed",
            new SQLException(
                "ORA-00001: unique constraint (FLYWAY_APP.UQ_SEAT_LOCATION) violated", "23000", 1));
    when(seats.insert(2, request)).thenThrow(failure);
    assertThatThrownBy(() -> service.createSeat(2, request))
        .isInstanceOfSatisfying(
            ResponseStatusException.class,
            error -> assertThat(error.getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
  }

  @Test
  void anotherUniqueConstraintIsPropagated() {
    var failure =
        new DataIntegrityViolationException(
            "insert failed",
            new SQLException(
                "ORA-00001: unique constraint (FLYWAY_APP.PK_SEATS) violated", "23000", 1));
    when(seats.insert(2, request)).thenThrow(failure);
    assertThatThrownBy(() -> service.createSeat(2, request)).isSameAs(failure);
  }
}
