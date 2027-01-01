-- The Jenkins runner creates a fresh schema and applies application migrations.
-- Plant Management scenarios create and clean up their own test records via API.
SELECT COUNT(*) AS category_count FROM categories;
SELECT COUNT(*) AS plant_count FROM plants;
