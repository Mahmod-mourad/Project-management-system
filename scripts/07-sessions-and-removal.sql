-- A token carries the number it was issued under. Signing out or changing the
-- password raises the number, and every earlier token stops working.
-- Run this before deploying the API that reads it.

ALTER TABLE profiles ADD COLUMN IF NOT EXISTS token_version INTEGER NOT NULL DEFAULT 0;

-- Removing an account removes its sign-in, which takes the profile with it. The
-- sign-in service does that as its own role, without public on the search path,
-- so the rule from 06 has to name where its tables are and run as its owner.
ALTER FUNCTION keep_one_administrator() SECURITY DEFINER SET search_path = public, pg_temp;
