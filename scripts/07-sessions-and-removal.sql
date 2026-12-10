-- A token carries the number it was issued under. Signing out or changing the
-- password raises the number, and every earlier token stops working.
-- Run this before deploying the API that reads it.

ALTER TABLE profiles ADD COLUMN IF NOT EXISTS token_version INTEGER NOT NULL DEFAULT 0;

-- Removing an account removes its sign-in, which takes the profile with it. The
-- sign-in service does that as its own role, without public on the search path,
-- so the rule from 06 has to name where its tables are and run as its owner.
ALTER FUNCTION keep_one_administrator() SECURITY DEFINER SET search_path = public, pg_temp;

-- Deleting a tenant row takes its profiles but leaves their sign-ins, which
-- nothing could remove afterwards. This takes both, or neither. The profiles go
-- first, with the tenant, so the one-administrator rule does not stand in the way.
CREATE OR REPLACE FUNCTION delete_tenant(target UUID)
RETURNS VOID LANGUAGE plpgsql SECURITY DEFINER SET search_path = public, pg_temp AS $$
DECLARE
  people UUID[];
BEGIN
  SELECT array_agg(id) INTO people FROM profiles WHERE tenant_id = target;
  DELETE FROM tenants WHERE id = target;
  DELETE FROM auth.users WHERE id = ANY (people);
END
$$;

-- It runs with its owner's rights, so only the API's key may call it.
REVOKE ALL ON FUNCTION delete_tenant(UUID) FROM PUBLIC;
DO $$
BEGIN
  IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'service_role') THEN
    REVOKE ALL ON FUNCTION delete_tenant(UUID) FROM anon, authenticated;
    GRANT EXECUTE ON FUNCTION delete_tenant(UUID) TO service_role;
  END IF;
END
$$;
