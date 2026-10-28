-- SQL*Plus demo for a migrated local database; run once per volume.
-- Fight dates and venues are historical. Start times, seating and bookings are fictional.
-- Negative IDs keep these examples separate from Oracle's generated IDs.
WHENEVER SQLERROR EXIT FAILURE ROLLBACK

INSERT INTO venues (id, name, city)
VALUES (-1, 'MGM Grand Garden Arena', 'Las Vegas');
INSERT INTO venues (id, name, city)
VALUES (-2, 'Madison Square Garden', 'New York');
INSERT INTO venues (id, name, city)
VALUES (-3, 'Wembley Stadium', 'London');
INSERT INTO venues (id, name, city)
VALUES (-4, 'Tokyo Dome', 'Tokyo');
INSERT INTO venues (id, name, city)
VALUES (-5, 'Kingdom Arena', 'Riyadh');

INSERT INTO sectors (venue_id, code)
VALUES (-1, 'RINGSIDE');
INSERT INTO sectors (venue_id, code)
VALUES (-2, 'RINGSIDE');
INSERT INTO sectors (venue_id, code)
VALUES (-3, 'FLOOR');
INSERT INTO sectors (venue_id, code)
VALUES (-4, 'RINGSIDE');
INSERT INTO sectors (venue_id, code)
VALUES (-5, 'RINGSIDE');
INSERT INTO sectors (venue_id, code)
VALUES (-5, 'LOWER_BOWL');

INSERT INTO seats (id, venue_id, sector_code, row_label, seat_number)
VALUES (-1, -1, 'RINGSIDE', 'A', 12);
INSERT INTO seats (id, venue_id, sector_code, row_label, seat_number)
VALUES (-2, -1, 'RINGSIDE', 'A', 13);
INSERT INTO seats (id, venue_id, sector_code, row_label, seat_number)
VALUES (-3, -2, 'RINGSIDE', 'A', 8);
INSERT INTO seats (id, venue_id, sector_code, row_label, seat_number)
VALUES (-4, -3, 'FLOOR', 'B', 16);
INSERT INTO seats (id, venue_id, sector_code, row_label, seat_number)
VALUES (-5, -4, 'RINGSIDE', 'A', 7);
INSERT INTO seats (id, venue_id, sector_code, row_label, seat_number)
VALUES (-6, -4, 'RINGSIDE', 'A', 8);
INSERT INTO seats (id, venue_id, sector_code, row_label, seat_number)
VALUES (-7, -5, 'RINGSIDE', 'A', 12);
INSERT INTO seats (id, venue_id, sector_code, row_label, seat_number)
VALUES (-8, -5, 'RINGSIDE', 'A', 13);
INSERT INTO seats (id, venue_id, sector_code, row_label, seat_number)
VALUES (-9, -5, 'LOWER_BOWL', 'C', 21);

INSERT INTO events (id, venue_id, name, starts_at)
VALUES (-1, -1, 'Mayweather vs. Pacquiao | WBA/WBC/WBO Welterweight',
  TIMESTAMP '2015-05-02 18:00:00 -07:00');
INSERT INTO events (id, venue_id, name, starts_at)
VALUES (-2, -2, 'Taylor vs. Serrano I | WBA/WBC/IBF/WBO Lightweight',
  TIMESTAMP '2022-04-30 18:00:00 -04:00');
INSERT INTO events (id, venue_id, name, starts_at)
VALUES (-3, -3, 'Joshua vs. Klitschko | WBA/IBF Heavyweight',
  TIMESTAMP '2017-04-29 18:00:00 +01:00');
INSERT INTO events (id, venue_id, name, starts_at)
VALUES (-4, -4, 'Inoue vs. Nery | WBA/WBC/IBF/WBO Super Bantamweight',
  TIMESTAMP '2024-05-06 18:00:00 +09:00');
INSERT INTO events (id, venue_id, name, starts_at)
VALUES (-5, -5, 'Fury vs. Usyk I | WBA/WBC/IBF/WBO Heavyweight',
  TIMESTAMP '2024-05-18 18:00:00 +03:00');
INSERT INTO events (id, venue_id, name, starts_at)
VALUES (-6, -5, 'Beterbiev vs. Bivol II | WBA/WBC/IBF/WBO Light Heavyweight',
  TIMESTAMP '2025-02-22 18:00:00 +03:00');

INSERT INTO event_seats (event_id, seat_id, venue_id)
VALUES (-1, -1, -1);
INSERT INTO event_seats (event_id, seat_id, venue_id)
VALUES (-1, -2, -1);
INSERT INTO event_seats (event_id, seat_id, venue_id)
VALUES (-2, -3, -2);
INSERT INTO event_seats (event_id, seat_id, venue_id)
VALUES (-3, -4, -3);
INSERT INTO event_seats (event_id, seat_id, venue_id)
VALUES (-4, -5, -4);
INSERT INTO event_seats (event_id, seat_id, venue_id)
VALUES (-4, -6, -4);
INSERT INTO event_seats (event_id, seat_id, venue_id)
VALUES (-5, -7, -5);
INSERT INTO event_seats (event_id, seat_id, venue_id)
VALUES (-5, -8, -5);
INSERT INTO event_seats (event_id, seat_id, venue_id)
VALUES (-6, -7, -5);
INSERT INTO event_seats (event_id, seat_id, venue_id)
VALUES (-6, -9, -5);

INSERT INTO customers (id, display_name)
VALUES (-1, 'Floyd Mayweather Jr.');
INSERT INTO customers (id, display_name)
VALUES (-2, 'Manny Pacquiao');
INSERT INTO customers (id, display_name)
VALUES (-3, 'Naoya Inoue');
INSERT INTO customers (id, display_name)
VALUES (-4, 'Dmitry Bivol');
INSERT INTO customers (id, display_name)
VALUES (-5, 'Oleksandr Usyk');
INSERT INTO customers (id, display_name)
VALUES (-6, 'Katie Taylor');
INSERT INTO customers (id, display_name)
VALUES (-7, 'Amanda Serrano');
INSERT INTO customers (id, display_name)
VALUES (-8, 'Lennox Lewis');

INSERT INTO reservations (id, event_id, customer_id, created_at)
VALUES (-1, -5, -1, TIMESTAMP '2024-05-10 11:00:00 +03:00');
INSERT INTO reservations (id, event_id, customer_id, created_at)
VALUES (-2, -6, -2, TIMESTAMP '2025-02-12 11:00:00 +03:00');
INSERT INTO reservations (id, event_id, customer_id, created_at)
VALUES (-3, -1, -3, TIMESTAMP '2015-04-20 11:00:00 -07:00');
INSERT INTO reservations (id, event_id, customer_id, created_at)
VALUES (-4, -1, -4, TIMESTAMP '2015-04-27 11:00:00 -07:00');
INSERT INTO reservations (id, event_id, customer_id, created_at)
VALUES (-5, -4, -5, TIMESTAMP '2024-05-01 11:00:00 +09:00');
INSERT INTO reservations (id, event_id, customer_id, created_at)
VALUES (-6, -3, -6, TIMESTAMP '2017-04-20 11:00:00 +01:00');
INSERT INTO reservations (id, event_id, customer_id, created_at)
VALUES (-7, -2, -7, TIMESTAMP '2022-04-21 11:00:00 -04:00');
INSERT INTO reservations (id, event_id, customer_id, created_at)
VALUES (-8, -6, -8, TIMESTAMP '2025-02-20 11:00:00 +03:00');

-- Kingdom Arena ringside A-12 is held for Fury vs. Usyk and released for Beterbiev vs. Bivol.
INSERT INTO reservation_items (reservation_id, event_id, seat_id)
VALUES (-1, -5, -7);
INSERT INTO reservation_items (reservation_id, event_id, seat_id, released_at)
VALUES (-2, -6, -7, TIMESTAMP '2025-02-19 14:00:00 +03:00');

-- MGM Grand ringside A-12 was released and then booked again with the adjacent seat.
INSERT INTO reservation_items (reservation_id, event_id, seat_id, released_at)
VALUES (-3, -1, -1, TIMESTAMP '2015-04-24 14:00:00 -07:00');
INSERT INTO reservation_items (reservation_id, event_id, seat_id)
VALUES (-4, -1, -1);
INSERT INTO reservation_items (reservation_id, event_id, seat_id)
VALUES (-4, -1, -2);

INSERT INTO reservation_items (reservation_id, event_id, seat_id)
VALUES (-5, -4, -5);
INSERT INTO reservation_items (reservation_id, event_id, seat_id)
VALUES (-6, -3, -4);
INSERT INTO reservation_items (reservation_id, event_id, seat_id, released_at)
VALUES (-7, -2, -3, TIMESTAMP '2022-04-27 14:00:00 -04:00');
INSERT INTO reservation_items (reservation_id, event_id, seat_id)
VALUES (-8, -6, -9);

COMMIT;

EXIT SUCCESS
