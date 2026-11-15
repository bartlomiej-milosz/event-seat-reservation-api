package dev.bartlomiejmilosz.reservations.seat;

public record SeatResponseDto(
    long id, long venueId, String sectorCode, String rowLabel, int seatNumber) {}
