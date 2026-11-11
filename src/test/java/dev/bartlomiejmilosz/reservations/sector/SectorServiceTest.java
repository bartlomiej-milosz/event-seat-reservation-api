package dev.bartlomiejmilosz.reservations.sector;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

import dev.bartlomiejmilosz.reservations.venue.VenueService;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

class SectorServiceTest {
  private final VenueService venues = mock(VenueService.class);
  private final SectorRepository sectors = mock(SectorRepository.class);
  private final SectorService service = new SectorService(venues, sectors);

  @Test
  void missingVenueStopsSectorCreation() {
    var missing = new ResponseStatusException(HttpStatus.NOT_FOUND);
    doThrow(missing).when(venues).requireVenue(4L);
    assertThatThrownBy(() -> service.createSector(4L, new CreateSectorRequestDto("FLOOR")))
        .isSameAs(missing);
    verifyNoInteractions(sectors);
  }

  @Test
  void unexpectedInsertErrorIsPropagated() {
    var failure = new DataIntegrityViolationException("unexpected constraint");
    doThrow(failure).when(sectors).insert(4L, "FLOOR");
    assertThatThrownBy(() -> service.createSector(4L, new CreateSectorRequestDto("FLOOR")))
        .isSameAs(failure);
  }
}
