-- The runner creates a fresh schema and applies the application migrations.
-- Category scenarios create and clean up their own records. Keep the baseline empty.
SELECT COUNT(*) AS category_count FROM categories;
SELECT COUNT(*) AS plant_count FROM plants;
