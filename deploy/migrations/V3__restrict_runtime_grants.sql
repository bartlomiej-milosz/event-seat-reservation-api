-- The deployed catalog reads and creates venues, sectors, seats and events.
-- Event creation also inserts the seat snapshot. Availability reads reservation items.
REVOKE UPDATE, DELETE ON venues FROM spring_app;
REVOKE UPDATE, DELETE ON sectors FROM spring_app;
REVOKE UPDATE, DELETE ON seats FROM spring_app;
REVOKE UPDATE, DELETE ON events FROM spring_app;
REVOKE UPDATE, DELETE ON event_seats FROM spring_app;
REVOKE SELECT, INSERT, UPDATE, DELETE ON customers FROM spring_app;
REVOKE SELECT, INSERT, UPDATE, DELETE ON reservations FROM spring_app;
REVOKE INSERT, UPDATE, DELETE ON reservation_items FROM spring_app;
