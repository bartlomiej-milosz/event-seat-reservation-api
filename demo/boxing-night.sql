-- SQL*Plus demo for a migrated local database; run once per volume.
-- Negative IDs keep these examples separate from Oracle's generated IDs.
WHENEVER SQLERROR EXIT FAILURE ROLLBACK
INSERT INTO venues (id, name, city)
VALUES (-1, 'Demo Arena', 'Warsaw');
INSERT INTO sectors (venue_id, code)
VALUES (-1, 'RINGSIDE');
INSERT INTO seats (
        id,
        venue_id,
        sector_code,
        row_label,
        seat_number
    )
VALUES (-1, -1, 'RINGSIDE', 'A', 12);
INSERT INTO events (id, venue_id, name, starts_at)
VALUES (
        -1,
        -1,
        'Friday Boxing Night',
        TIMESTAMP '2027-03-05 19:00:00 +01:00'
    );
INSERT INTO events (id, venue_id, name, starts_at)
VALUES (
        -2,
        -1,
        'Saturday Boxing Night',
        TIMESTAMP '2027-03-06 19:00:00 +01:00'
    );
INSERT INTO event_seats (event_id, seat_id, venue_id)
VALUES (-1, -1, -1);
INSERT INTO event_seats (event_id, seat_id, venue_id)
VALUES (-2, -1, -1);
INSERT INTO customers (id, display_name)
VALUES (-1, 'Demo customer');
INSERT INTO reservations (id, customer_id, event_id)
VALUES (-1, -1, -1);
INSERT INTO reservation_items (reservation_id, event_id, seat_id)
VALUES (-1, -1, -1);
COMMIT;
EXIT SUCCESS
