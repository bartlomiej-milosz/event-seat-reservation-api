package dev.bartlomiejmilosz.reservations.seat;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "seats")
class Seat {
  @Id private Long id;

  @Column(name = "venue_id", nullable = false)
  private Long venueId;

  @Column(name = "sector_code", nullable = false, length = 24)
  private String sectorCode;

  @Column(name = "row_label", nullable = false, length = 16)
  private String rowLabel;

  @Column(name = "seat_number", nullable = false, precision = 6, scale = 0)
  private Integer seatNumber;

  protected Seat() {}

  SeatResponseDto toResponseDto() {
    return new SeatResponseDto(id, venueId, sectorCode, rowLabel, seatNumber);
  }
}
