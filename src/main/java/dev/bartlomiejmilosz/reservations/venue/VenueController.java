package dev.bartlomiejmilosz.reservations.venue;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/venues")
class VenueController {
  private final VenueService service;

  VenueController(VenueService service) {
    this.service = service;
  }

  @Operation(summary = "List venues by city and name")
  @GetMapping
  List<VenueResponseDto> listVenues() {
    return service.listVenues();
  }

  @Operation(summary = "Create a venue")
  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  VenueResponseDto createVenue(@Valid @RequestBody CreateVenueRequestDto request) {
    return service.createVenue(request);
  }
}
