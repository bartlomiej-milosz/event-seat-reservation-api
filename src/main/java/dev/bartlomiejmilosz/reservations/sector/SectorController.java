package dev.bartlomiejmilosz.reservations.sector;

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
@RequestMapping("/api/venues/{venueId}/sectors")
class SectorController {
  private final SectorService service;

  SectorController(SectorService service) {
    this.service = service;
  }

  @Operation(summary = "List a venue's sectors by code")
  @GetMapping
  List<SectorResponseDto> listSectors(@PathVariable long venueId) {
    return service.listSectors(venueId);
  }

  @Operation(summary = "Add a sector to a venue")
  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  SectorResponseDto createSector(
      @PathVariable long venueId, @Valid @RequestBody CreateSectorRequestDto request) {
    return service.createSector(venueId, request);
  }
}
