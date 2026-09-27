package dev.bartlomiejmilosz.reservations.event;

class VenueNotFoundException extends RuntimeException {
  VenueNotFoundException(long venueId, Throwable cause) {
    super("Venue %d does not exist.".formatted(venueId), cause);
  }
}
