-- Set when someone reports a forgotten password. The administration sees the request
-- until it gives a new password or dismisses it.
ALTER TABLE users
    ADD COLUMN password_requested_at timestamptz;
