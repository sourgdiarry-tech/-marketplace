USE marketplace;

-- Check this query first. Resolve duplicate ADMIN rows before applying the migration.
SELECT id, nom, email
FROM utilisateur
WHERE role = 'ADMIN';

-- Run once on databases created before admin uniqueness was added to schema.sql.
ALTER TABLE utilisateur
  ADD COLUMN admin_unique TINYINT GENERATED ALWAYS AS (
    CASE WHEN role = 'ADMIN' THEN 1 ELSE NULL END
  ) STORED,
  ADD UNIQUE KEY uq_utilisateur_admin_unique (admin_unique);
