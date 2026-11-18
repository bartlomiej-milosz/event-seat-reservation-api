package dev.bartlomiejmilosz.reservations.event;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;

@Entity
@Table(name = "events")
class Event {
  @Id private Long id;

  @Column(name = "venue_id", nullable = false)
  private Long venueId;

  @Column(nullable = false, length = 160)
  private String name;

  @Column(name = "starts_at", nullable = false)
  private OffsetDateTime startsAt;

  protected Event() {}

  EventResponseDto toResponseDto() {
    return new EventResponseDto(id, venueId, name, startsAt);
  }
}
