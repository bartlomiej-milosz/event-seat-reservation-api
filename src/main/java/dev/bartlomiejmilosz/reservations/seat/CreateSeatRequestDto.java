package dev.bartlomiejmilosz.reservations.seat;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

record CreateSeatRequestDto(
    @NotBlank @Size(max = 24) String sectorCode,
    @NotBlank @Size(max = 16) String rowLabel,
    @NotNull @Min(1) @Max(999999) Integer seatNumber) {}
