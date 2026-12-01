-- =====================================================================
-- Aligne la table users sur le MCD validé :
--   - statut PENDING / ACTIVE / INACTIVE
--   - booléen email_verified (validation de l'email à l'inscription)
--   - photo_url (au lieu de photo_path)
-- Les données existantes sont converties sans perte.
-- =====================================================================

ALTER TABLE users ADD COLUMN email_verified BOOLEAN NOT NULL DEFAULT FALSE;

ALTER TABLE users DROP CONSTRAINT ck_users_status;

-- Un compte qui a dépassé l'étape « email à confirmer » a forcément un email vérifié
UPDATE users SET email_verified = TRUE WHERE status <> 'PENDING_EMAIL';
UPDATE users SET status = 'PENDING' WHERE status IN ('PENDING_EMAIL', 'PENDING_APPROVAL');

ALTER TABLE users
    ADD CONSTRAINT ck_users_status CHECK (status IN ('PENDING', 'ACTIVE', 'INACTIVE'));
ALTER TABLE users ALTER COLUMN status SET DEFAULT 'PENDING';

ALTER TABLE users RENAME COLUMN photo_path TO photo_url;
