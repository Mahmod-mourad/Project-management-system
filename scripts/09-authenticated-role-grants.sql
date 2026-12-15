-- Table privileges for the role the API's per-request tokens run as.
--
-- The API signs a short-lived token with role = 'authenticated' and the
-- caller's tenant_id (see backend/src/supabase/supabase.service.ts). PostgREST
-- switches to that role, so it needs ordinary privileges on the tables; the row
-- level security policies from 08 then decide which rows it may touch. Without
-- these grants every query answers "permission denied".
--
-- Only the tables a tenant's own requests use. subscription_plans and the
-- subscription tables stay with the service role: nothing in a tenant's
-- requests reads them. Wrapped in a role check so these scripts still run on a
-- plain PostgreSQL, where `authenticated` does not exist.
DO $$
DECLARE
  t TEXT;
BEGIN
  IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'authenticated') THEN
    EXECUTE 'GRANT USAGE ON SCHEMA public TO authenticated';
    FOREACH t IN ARRAY ARRAY['tenants', 'profiles', 'projects', 'project_members', 'tasks', 'notifications'] LOOP
      EXECUTE format('GRANT SELECT, INSERT, UPDATE, DELETE ON %I TO authenticated', t);
    END LOOP;
    EXECUTE 'GRANT EXECUTE ON FUNCTION current_tenant_id() TO authenticated';
  END IF;
END
$$;
