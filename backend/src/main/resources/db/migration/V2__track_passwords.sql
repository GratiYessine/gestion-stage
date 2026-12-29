-- A password given by the administration is temporary: its owner must replace it.
-- The date of the last change ends the sessions opened with an older password.
ALTER TABLE users
    ADD COLUMN password_temporary  boolean NOT NULL DEFAULT false,
    ADD COLUMN password_changed_at timestamptz,
    ADD CONSTRAINT ck_users_password_date CHECK ((password_hash = '!') = (password_changed_at IS NULL));
