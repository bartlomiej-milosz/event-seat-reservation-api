package dev.bartlomiejmilosz.reservations.event;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;

@Entity
@Table(name = "events")
class Event {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "id")
  private Long id;

  @Column(name = "venue_id", nullable = false)
  private Long venueId;

  @Column(name = "name", nullable = false, length = 160)
  private String name;

  @Column(name = "starts_at", nullable = false)
  private OffsetDateTime startsAt;

  protected Event() {}

  Event(Long venueId, String name, OffsetDateTime startsAt) {
    this.venueId = venueId;
    this.name = name;
    this.startsAt = startsAt;
  }

  Long getId() {
    return this.id;
  }

  Long getVenueId() {
    return this.venueId;
  }

  String getName() {
    return this.name;
  }

  OffsetDateTime getStartsAt() {
    return this.startsAt;
  }
}
