-- Jenkins runs this once, on a new and empty test database.
-- The Sales scenarios create and delete their own test data. They only need one thing that
-- they cannot delete again: a purchase by another client (TC-SALES-UI-15, BUG-016).
-- This client cannot log in, because the password hash is not a real one.
INSERT INTO users (username, full_name, email, password_hash, role, status, created_at)
VALUES ('other_client', 'Other Client', 'other_client@example.test', 'no-login', 'CLIENT', 'ACTIVE', '2026-11-25 04:00:00');
SET @client = LAST_INSERT_ID();

INSERT INTO categories (name, parent_id, created_at) VALUES ('Fixture', NULL, '2026-11-25 04:00:00');
INSERT INTO categories (name, parent_id, created_at) VALUES ('FixtureSub', LAST_INSERT_ID(), '2026-11-25 04:00:00');
INSERT INTO plants (name, category_id, price, quantity, created_at)
VALUES ('Fixture Fern', LAST_INSERT_ID(), 20.00, 9, '2026-11-25 04:00:00');

INSERT INTO sales (plant_id, customer_id, quantity, unit_price, total_price, sold_at)
VALUES (LAST_INSERT_ID(), @client, 1, 20.00, 20.00, '2026-11-25 04:00:00');
