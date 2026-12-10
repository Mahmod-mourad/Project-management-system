-- An organisation without an administrator cannot add or manage anyone. The API
-- checks this when someone deletes their own account, but a role change, a
-- removal, or two requests at the same moment get past a check made in the API.

-- SECURITY DEFINER and the search path: the sign-in service deletes accounts as
-- its own role, without public on the path.
CREATE OR REPLACE FUNCTION keep_one_administrator()
RETURNS TRIGGER AS $$
BEGIN
  IF OLD.role = 'admin' AND (TG_OP = 'DELETE' OR NEW.role <> 'admin') THEN
    -- Holding the tenant row makes concurrent removals take turns. No row means
    -- the tenant itself is being deleted, and its profiles go with it.
    PERFORM 1 FROM tenants WHERE id = OLD.tenant_id FOR NO KEY UPDATE;

    IF FOUND AND NOT EXISTS (
      SELECT 1 FROM profiles WHERE tenant_id = OLD.tenant_id AND role = 'admin' AND id <> OLD.id
    ) THEN
      RAISE EXCEPTION 'profiles_last_admin' USING ERRCODE = 'check_violation';
    END IF;
  END IF;

  IF TG_OP = 'DELETE' THEN RETURN OLD; END IF;
  RETURN NEW;
END;
$$ LANGUAGE plpgsql SECURITY DEFINER SET search_path = public, pg_temp;

DROP TRIGGER IF EXISTS profiles_keep_one_administrator ON profiles;
CREATE TRIGGER profiles_keep_one_administrator BEFORE UPDATE OF role OR DELETE ON profiles
  FOR EACH ROW EXECUTE FUNCTION keep_one_administrator();
