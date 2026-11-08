package dev.bartlomiejmilosz.reservations.venue;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

record CreateVenueRequestDto(
    @NotBlank @Size(max = 120) String name, @NotBlank @Size(max = 120) String city) {}
