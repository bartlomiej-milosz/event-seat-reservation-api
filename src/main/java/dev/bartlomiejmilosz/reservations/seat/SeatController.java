package dev.bartlomiejmilosz.reservations.seat;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/venues/{venueId}/seats")
class SeatController {
  private final SeatService service;

  SeatController(SeatService service) {
    this.service = service;
  }

  @Operation(summary = "List a venue's physical seats by sector, row and number")
  @GetMapping
  List<SeatResponseDto> listSeats(@PathVariable long venueId) {
    return service.listSeats(venueId);
  }

  @Operation(summary = "Add a numbered seat to a sector")
  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  SeatResponseDto createSeat(
      @PathVariable long venueId, @Valid @RequestBody CreateSeatRequestDto request) {
    return service.createSeat(venueId, request);
  }
}
