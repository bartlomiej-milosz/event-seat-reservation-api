package dev.bartlomiejmilosz.reservations.event;

import java.time.OffsetDateTime;

public record EventResponseDto(long id, long venueId, String name, OffsetDateTime startsAt) {}
