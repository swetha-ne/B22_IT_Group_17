-- The runner creates a fresh schema and applies the application migrations.
-- Buy Plant, My Purchases, and Admin Dashboard scenarios create and clean up
-- their own records via API fixtures. Keep the baseline empty aside from the
-- seeded Admin and Client accounts.
SELECT COUNT(*) AS category_count FROM categories;
SELECT COUNT(*) AS plant_count FROM plants;
SELECT COUNT(*) AS sale_count FROM sales;
