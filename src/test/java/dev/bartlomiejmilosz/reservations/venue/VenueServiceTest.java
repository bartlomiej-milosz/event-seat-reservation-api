package dev.bartlomiejmilosz.reservations.venue;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

class VenueServiceTest {
  private final VenueRepository venues = mock(VenueRepository.class);
  private final VenueService service = new VenueService(venues);

  @Test
  void returnsDatabaseGeneratedId() {
    var request = new CreateVenueRequestDto("Arena", "Warsaw");
    when(venues.insert(request)).thenReturn(42L);
    assertThat(service.createVenue(request))
        .isEqualTo(new VenueResponseDto(42L, "Arena", "Warsaw"));
  }

  @Test
  void missingVenueReturnsNotFound() {
    when(venues.exists(42L)).thenReturn(false);
    assertThatThrownBy(() -> service.requireVenue(42L))
        .isInstanceOfSatisfying(
            ResponseStatusException.class,
            error -> assertThat(error.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
  }
}
