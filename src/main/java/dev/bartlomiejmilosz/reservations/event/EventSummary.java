package dev.bartlomiejmilosz.reservations.event;

import java.time.OffsetDateTime;

public record EventSummary(Long id, Long venueId, String name, OffsetDateTime startsAt) {}
