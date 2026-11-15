package dev.bartlomiejmilosz.reservations.seat;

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
class SeatService {
  private final VenueService venues;
  private final SeatRepository seats;

  SeatService(VenueService venues, SeatRepository seats) {
    this.venues = venues;
    this.seats = seats;
  }

  List<SeatResponseDto> listSeats(long venueId) {
    venues.requireVenue(venueId);
    return seats.findByVenue(venueId);
  }

  @Transactional
  SeatResponseDto createSeat(long venueId, CreateSeatRequestDto request) {
    venues.requireVenue(venueId);
    try {
      long id = seats.insert(venueId, request);
      return new SeatResponseDto(
          id, venueId, request.sectorCode(), request.rowLabel(), request.seatNumber());
    } catch (DataIntegrityViolationException ex) {
      if (OracleConstraint.matches(ex, OracleConstraint.UNIQUE_VIOLATION, "UQ_SEAT_LOCATION")) {
        throw new ResponseStatusException(
            HttpStatus.CONFLICT, "Seat already exists in this row and sector.", ex);
      }
      if (OracleConstraint.matches(ex, OracleConstraint.PARENT_KEY_NOT_FOUND, "FK_SEAT_SECTOR")) {
        throw new ResponseStatusException(
            HttpStatus.UNPROCESSABLE_CONTENT, "Sector does not exist at this venue.", ex);
      }
      throw ex;
    }
  }
}
