-- Tenant isolation inside the database.
--
-- Until now isolation was only as good as the API remembering .eq("tenant_id")
-- in every query: row level security was on with no policy, and nothing stopped
-- a row from pointing into another tenant. This script adds two layers that do
-- not depend on the API:
--
-- 1. Row level security policies keyed on the tenant the session belongs to
--    (current_tenant_id() below). They apply to every role that does not bypass
--    row level security, which is every role except service_role and the table
--    owner. With no tenant set they match nothing, so a session that forgot to
--    say who it is sees and changes nothing.
--
-- 2. A trigger that refuses a row linking to another tenant's project, user or
--    task. This one also holds for service_role, because triggers are not
--    bypassed, so a missed tenant filter in the API can no longer create a
--    cross-tenant link.
--
-- What this does NOT do: the API still connects as service_role, which bypasses
-- policies. Moving it onto a role that obeys them needs a per-request database
-- session carrying the tenant; see ARCHITECTURE.md ("Tenant isolation").
--
-- Safe to run again: policies are dropped and re-created, functions replaced.

-- ---------------------------------------------------------------------------
-- Who is asking?
--
-- Either the signed-in token PostgREST verified (request.jwt.claims, which it
-- sets for each request) or a session setting for a direct connection:
--     SET LOCAL app.tenant_id = '<uuid>';
-- Unset, empty or malformed means no tenant.
-- ---------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION current_tenant_id()
RETURNS UUID
LANGUAGE plpgsql STABLE AS $$
DECLARE
  claims TEXT := current_setting('request.jwt.claims', true);
  raw TEXT;
BEGIN
  raw := NULLIF(current_setting('app.tenant_id', true), '');
  IF raw IS NULL AND claims IS NOT NULL AND claims <> '' THEN
    BEGIN
      raw := claims::jsonb ->> 'tenant_id';
    EXCEPTION WHEN others THEN
      raw := NULL;
    END;
  END IF;
  RETURN raw::uuid;
EXCEPTION WHEN invalid_text_representation THEN
  RETURN NULL;
END
$$;

-- ---------------------------------------------------------------------------
-- Policies. FOR ALL covers reads and writes; WITH CHECK (the same expression)
-- stops a row from being written or moved into another tenant.
-- ---------------------------------------------------------------------------
DO $$
DECLARE
  t TEXT;
BEGIN
  FOREACH t IN ARRAY ARRAY['profiles', 'projects', 'tasks', 'notifications', 'subscriptions', 'usage_tracking'] LOOP
    EXECUTE format('DROP POLICY IF EXISTS tenant_isolation ON %I', t);
    EXECUTE format(
      'CREATE POLICY tenant_isolation ON %I FOR ALL USING (tenant_id = current_tenant_id()) WITH CHECK (tenant_id = current_tenant_id())',
      t);
  END LOOP;
END
$$;

-- A tenant sees and edits only its own row.
DROP POLICY IF EXISTS tenant_isolation ON tenants;
CREATE POLICY tenant_isolation ON tenants FOR ALL
  USING (id = current_tenant_id()) WITH CHECK (id = current_tenant_id());

-- Members have no tenant_id of their own: they belong to their project's tenant.
DROP POLICY IF EXISTS tenant_isolation ON project_members;
CREATE POLICY tenant_isolation ON project_members FOR ALL
  USING (EXISTS (SELECT 1 FROM projects p WHERE p.id = project_id AND p.tenant_id = current_tenant_id()))
  WITH CHECK (EXISTS (SELECT 1 FROM projects p WHERE p.id = project_id AND p.tenant_id = current_tenant_id()));

-- subscription_plans is the shared price list and keeps no policy: the API
-- reads it, and nobody else has any reason to.

-- ---------------------------------------------------------------------------
-- No link may leave its tenant.
--
-- SECURITY DEFINER so the check sees the other row whatever the caller's row
-- level security allows; otherwise a policy could hide exactly the row that
-- proves the link is foreign.
-- ---------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION enforce_same_tenant()
RETURNS TRIGGER
LANGUAGE plpgsql SECURITY DEFINER SET search_path = public, pg_temp AS $$
DECLARE
  target_tenant UUID;
  own_tenant UUID;
BEGIN
  IF TG_TABLE_NAME = 'tasks' THEN
    IF NEW.project_id IS NOT NULL THEN
      SELECT tenant_id INTO target_tenant FROM projects WHERE id = NEW.project_id;
      IF target_tenant IS DISTINCT FROM NEW.tenant_id THEN
        RAISE EXCEPTION 'tasks.project_id belongs to another tenant' USING ERRCODE = 'check_violation';
      END IF;
    END IF;
    IF NEW.assignee_id IS NOT NULL THEN
      SELECT tenant_id INTO target_tenant FROM profiles WHERE id = NEW.assignee_id;
      IF target_tenant IS DISTINCT FROM NEW.tenant_id THEN
        RAISE EXCEPTION 'tasks.assignee_id belongs to another tenant' USING ERRCODE = 'check_violation';
      END IF;
    END IF;
  ELSIF TG_TABLE_NAME = 'projects' THEN
    IF NEW.manager_id IS NOT NULL THEN
      SELECT tenant_id INTO target_tenant FROM profiles WHERE id = NEW.manager_id;
      IF target_tenant IS DISTINCT FROM NEW.tenant_id THEN
        RAISE EXCEPTION 'projects.manager_id belongs to another tenant' USING ERRCODE = 'check_violation';
      END IF;
    END IF;
  ELSIF TG_TABLE_NAME = 'notifications' THEN
    SELECT tenant_id INTO target_tenant FROM profiles WHERE id = NEW.user_id;
    IF target_tenant IS DISTINCT FROM NEW.tenant_id THEN
      RAISE EXCEPTION 'notifications.user_id belongs to another tenant' USING ERRCODE = 'check_violation';
    END IF;
  ELSIF TG_TABLE_NAME = 'project_members' THEN
    SELECT tenant_id INTO own_tenant FROM projects WHERE id = NEW.project_id;
    SELECT tenant_id INTO target_tenant FROM profiles WHERE id = NEW.user_id;
    IF target_tenant IS DISTINCT FROM own_tenant THEN
      RAISE EXCEPTION 'project_members links a user to another tenant''s project' USING ERRCODE = 'check_violation';
    END IF;
  END IF;

  RETURN NEW;
END
$$;

DROP TRIGGER IF EXISTS tasks_same_tenant ON tasks;
CREATE TRIGGER tasks_same_tenant BEFORE INSERT OR UPDATE OF tenant_id, project_id, assignee_id ON tasks
  FOR EACH ROW EXECUTE FUNCTION enforce_same_tenant();

DROP TRIGGER IF EXISTS projects_same_tenant ON projects;
CREATE TRIGGER projects_same_tenant BEFORE INSERT OR UPDATE OF tenant_id, manager_id ON projects
  FOR EACH ROW EXECUTE FUNCTION enforce_same_tenant();

DROP TRIGGER IF EXISTS notifications_same_tenant ON notifications;
CREATE TRIGGER notifications_same_tenant BEFORE INSERT OR UPDATE OF tenant_id, user_id ON notifications
  FOR EACH ROW EXECUTE FUNCTION enforce_same_tenant();

DROP TRIGGER IF EXISTS project_members_same_tenant ON project_members;
CREATE TRIGGER project_members_same_tenant BEFORE INSERT OR UPDATE OF project_id, user_id ON project_members
  FOR EACH ROW EXECUTE FUNCTION enforce_same_tenant();

-- Same grants as the other scripts: only the API's role may call what runs with
-- its owner's rights.
REVOKE ALL ON FUNCTION enforce_same_tenant() FROM PUBLIC;
DO $$
BEGIN
  IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'service_role') THEN
    EXECUTE 'GRANT USAGE ON SCHEMA public TO service_role';
    EXECUTE 'GRANT ALL ON ALL TABLES IN SCHEMA public TO service_role';
    EXECUTE 'GRANT EXECUTE ON FUNCTION current_tenant_id() TO service_role';
  END IF;
END
$$;
