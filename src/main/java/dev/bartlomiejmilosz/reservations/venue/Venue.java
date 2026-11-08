package dev.bartlomiejmilosz.reservations.venue;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "venues")
class Venue {
  @Id private Long id;

  @Column(nullable = false, length = 120)
  private String name;

  @Column(nullable = false, length = 120)
  private String city;

  protected Venue() {}

  VenueResponseDto toResponseDto() {
    return new VenueResponseDto(id, name, city);
  }
}
