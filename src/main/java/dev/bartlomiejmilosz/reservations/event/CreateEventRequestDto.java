package dev.bartlomiejmilosz.reservations.event;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.OffsetDateTime;

record CreateEventRequestDto(
    @NotNull @Positive Long venueId,
    @NotBlank @Size(max = 160) String name,
    @NotNull @Future OffsetDateTime startsAt) {}
