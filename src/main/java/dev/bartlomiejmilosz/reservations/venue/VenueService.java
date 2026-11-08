package dev.bartlomiejmilosz.reservations.venue;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
public class VenueService {
  private final VenueRepository venues;

  VenueService(VenueRepository venues) {
    this.venues = venues;
  }

  List<VenueResponseDto> listVenues() {
    return venues.findAll();
  }

  public void requireVenue(long venueId) {
    if (!venues.exists(venueId)) {
      throw new ResponseStatusException(
          HttpStatus.NOT_FOUND, "Venue %d does not exist.".formatted(venueId));
    }
  }

  @Transactional
  VenueResponseDto createVenue(CreateVenueRequestDto request) {
    long id = venues.insert(request);
    return new VenueResponseDto(id, request.name(), request.city());
  }
}
