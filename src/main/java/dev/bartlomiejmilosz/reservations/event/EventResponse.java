package dev.bartlomiejmilosz.reservations.event;

import java.time.OffsetDateTime;

public record EventResponse(Long id, Long venueId, String name, OffsetDateTime startsAt) {}
