-- The runner creates a fresh schema and applies the application migrations.
-- User Management and Client Registration scenarios create their own clients,
-- so the baseline stays empty apart from the seeded Admin and Client accounts.
SELECT role, COUNT(*) AS user_count FROM users GROUP BY role;
