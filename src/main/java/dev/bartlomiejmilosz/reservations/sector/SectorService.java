package dev.bartlomiejmilosz.reservations.sector;

import dev.bartlomiejmilosz.reservations.persistence.OracleConstraint;
import dev.bartlomiejmilosz.reservations.venue.VenueService;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
class SectorService {
  private final VenueService venues;
  private final SectorRepository sectors;

  SectorService(VenueService venues, SectorRepository sectors) {
    this.venues = venues;
    this.sectors = sectors;
  }

  List<SectorResponseDto> listSectors(long venueId) {
    venues.requireVenue(venueId);
    return sectors.findByVenue(venueId);
  }

  @Transactional
  SectorResponseDto createSector(long venueId, CreateSectorRequestDto request) {
    venues.requireVenue(venueId);
    try {
      sectors.insert(venueId, request.code());
    } catch (DataIntegrityViolationException ex) {
      if (OracleConstraint.matches(ex, OracleConstraint.UNIQUE_VIOLATION, "PK_SECTORS")) {
        throw new ResponseStatusException(
            HttpStatus.CONFLICT, "Sector already exists at this venue.", ex);
      }
      throw ex;
    }
    return new SectorResponseDto(venueId, request.code());
  }
}
