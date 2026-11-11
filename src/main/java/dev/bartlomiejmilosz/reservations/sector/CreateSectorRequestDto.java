package dev.bartlomiejmilosz.reservations.sector;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

record CreateSectorRequestDto(@NotBlank @Size(max = 24) String code) {}
