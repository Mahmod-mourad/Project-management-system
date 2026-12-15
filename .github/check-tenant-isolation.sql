-- Proves, against the real schema and real Postgres, that one tenant cannot
-- read or write another's rows. Run after scripts/*.sql. Nothing is kept.
--
-- "probe" stands for any role that does not bypass row level security (anon,
-- authenticated, a future tenant-scoped API role). The superuser CI connects
-- as bypasses it, so every assertion about policies runs under SET LOCAL ROLE.
BEGIN;

CREATE ROLE tenant_probe NOLOGIN;
GRANT USAGE ON SCHEMA public TO tenant_probe;
GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA public TO tenant_probe;

INSERT INTO auth.users (id) VALUES
  ('bbbbbbbb-0000-4000-a000-0000000000a1'), ('bbbbbbbb-0000-4000-a000-0000000000b1');
INSERT INTO tenants (id, name) VALUES
  ('bbbbbbbb-0000-4000-a000-00000000000a', 'Tenant A'),
  ('bbbbbbbb-0000-4000-a000-00000000000b', 'Tenant B');
INSERT INTO profiles (id, tenant_id, email, full_name, role) VALUES
  ('bbbbbbbb-0000-4000-a000-0000000000a1', 'bbbbbbbb-0000-4000-a000-00000000000a', 'a@example.com', 'A', 'admin'),
  ('bbbbbbbb-0000-4000-a000-0000000000b1', 'bbbbbbbb-0000-4000-a000-00000000000b', 'b@example.com', 'B', 'admin');
INSERT INTO projects (id, tenant_id, name) VALUES
  ('bbbbbbbb-0000-4000-a000-0000000000a2', 'bbbbbbbb-0000-4000-a000-00000000000a', 'Project A'),
  ('bbbbbbbb-0000-4000-a000-0000000000b2', 'bbbbbbbb-0000-4000-a000-00000000000b', 'Project B');
INSERT INTO tasks (id, tenant_id, project_id, title, assignee_id) VALUES
  ('bbbbbbbb-0000-4000-a000-0000000000a3', 'bbbbbbbb-0000-4000-a000-00000000000a', 'bbbbbbbb-0000-4000-a000-0000000000a2', 'Task A', 'bbbbbbbb-0000-4000-a000-0000000000a1'),
  ('bbbbbbbb-0000-4000-a000-0000000000b3', 'bbbbbbbb-0000-4000-a000-00000000000b', 'bbbbbbbb-0000-4000-a000-0000000000b2', 'Task B', 'bbbbbbbb-0000-4000-a000-0000000000b1');
INSERT INTO project_members (project_id, user_id) VALUES
  ('bbbbbbbb-0000-4000-a000-0000000000a2', 'bbbbbbbb-0000-4000-a000-0000000000a1'),
  ('bbbbbbbb-0000-4000-a000-0000000000b2', 'bbbbbbbb-0000-4000-a000-0000000000b1');
-- The assignment trigger already wrote one notification per task.

-- ---------------------------------------------------------------------------
-- 1. A session with no tenant sees and changes nothing.
-- ---------------------------------------------------------------------------
SET LOCAL ROLE tenant_probe;
DO $$
DECLARE
  seen INT;
BEGIN
  SELECT count(*) INTO seen FROM tasks;
  IF seen <> 0 THEN RAISE 'no tenant set, yet % tasks are visible', seen; END IF;
  SELECT count(*) INTO seen FROM tenants;
  IF seen <> 0 THEN RAISE 'no tenant set, yet % tenants are visible', seen; END IF;
END
$$;

-- ---------------------------------------------------------------------------
-- 2. Tenant A reads only its own rows, in every table.
-- ---------------------------------------------------------------------------
SET LOCAL app.tenant_id = 'bbbbbbbb-0000-4000-a000-00000000000a';
DO $$
DECLARE
  foreign_rows INT := 0;
  n INT;
BEGIN
  SELECT count(*) INTO n FROM tasks WHERE tenant_id <> 'bbbbbbbb-0000-4000-a000-00000000000a';         foreign_rows := foreign_rows + n;
  SELECT count(*) INTO n FROM projects WHERE tenant_id <> 'bbbbbbbb-0000-4000-a000-00000000000a';      foreign_rows := foreign_rows + n;
  SELECT count(*) INTO n FROM profiles WHERE tenant_id <> 'bbbbbbbb-0000-4000-a000-00000000000a';      foreign_rows := foreign_rows + n;
  SELECT count(*) INTO n FROM notifications WHERE tenant_id <> 'bbbbbbbb-0000-4000-a000-00000000000a'; foreign_rows := foreign_rows + n;
  SELECT count(*) INTO n FROM tenants WHERE id <> 'bbbbbbbb-0000-4000-a000-00000000000a';              foreign_rows := foreign_rows + n;
  SELECT count(*) INTO n FROM project_members WHERE project_id = 'bbbbbbbb-0000-4000-a000-0000000000b2'; foreign_rows := foreign_rows + n;
  IF foreign_rows <> 0 THEN RAISE 'tenant A can see % rows of tenant B', foreign_rows; END IF;

  SELECT count(*) INTO n FROM tasks;
  IF n <> 1 THEN RAISE 'tenant A should see exactly its own task, saw %', n; END IF;
  SELECT count(*) INTO n FROM project_members;
  IF n <> 1 THEN RAISE 'tenant A should see exactly its own membership, saw %', n; END IF;
END
$$;

-- ---------------------------------------------------------------------------
-- 3. Tenant A cannot change or delete tenant B's rows: they are not there.
-- ---------------------------------------------------------------------------
DO $$
DECLARE
  n INT;
BEGIN
  UPDATE tasks SET title = 'hijacked' WHERE id = 'bbbbbbbb-0000-4000-a000-0000000000b3';
  GET DIAGNOSTICS n = ROW_COUNT;
  IF n <> 0 THEN RAISE 'tenant A updated % of tenant B''s tasks', n; END IF;

  DELETE FROM projects WHERE id = 'bbbbbbbb-0000-4000-a000-0000000000b2';
  GET DIAGNOSTICS n = ROW_COUNT;
  IF n <> 0 THEN RAISE 'tenant A deleted % of tenant B''s projects', n; END IF;

  UPDATE profiles SET role = 'member' WHERE tenant_id = 'bbbbbbbb-0000-4000-a000-00000000000b';
  GET DIAGNOSTICS n = ROW_COUNT;
  IF n <> 0 THEN RAISE 'tenant A changed % of tenant B''s profiles', n; END IF;
END
$$;

-- ---------------------------------------------------------------------------
-- 4. Tenant A cannot write a row into tenant B, or move one of its own there.
-- ---------------------------------------------------------------------------
DO $$
BEGIN
  INSERT INTO tasks (tenant_id, title) VALUES ('bbbbbbbb-0000-4000-a000-00000000000b', 'planted');
  RAISE 'tenant A planted a task in tenant B';
EXCEPTION WHEN insufficient_privilege THEN
  NULL;  -- row-level security: new row violates policy
END
$$;

DO $$
BEGIN
  UPDATE tasks SET tenant_id = 'bbbbbbbb-0000-4000-a000-00000000000b'
   WHERE id = 'bbbbbbbb-0000-4000-a000-0000000000a3';
  RAISE 'tenant A moved a task into tenant B';
EXCEPTION WHEN insufficient_privilege OR check_violation THEN
  NULL;  -- the policy, or the same-tenant trigger, which runs first
END
$$;

-- Its own tenant still works: the policies are not simply denying everything.
DO $$
DECLARE
  n INT;
BEGIN
  INSERT INTO tasks (tenant_id, title) VALUES ('bbbbbbbb-0000-4000-a000-00000000000a', 'legit');
  UPDATE tasks SET title = 'legit 2' WHERE title = 'legit';
  GET DIAGNOSTICS n = ROW_COUNT;
  IF n <> 1 THEN RAISE 'tenant A could not update its own task'; END IF;
END
$$;

-- ---------------------------------------------------------------------------
-- 5. A malformed tenant setting means no tenant, not an error that leaks.
-- ---------------------------------------------------------------------------
SET LOCAL app.tenant_id = 'not-a-uuid';
DO $$
DECLARE
  n INT;
BEGIN
  SELECT count(*) INTO n FROM tasks;
  IF n <> 0 THEN RAISE 'a malformed tenant id exposed % tasks', n; END IF;
END
$$;

-- ---------------------------------------------------------------------------
-- 6. Links across tenants are refused for every role, the superuser CI
--    connects as included (which, like service_role, bypasses the policies).
-- ---------------------------------------------------------------------------
RESET ROLE;
RESET app.tenant_id;

DO $$
BEGIN
  INSERT INTO tasks (tenant_id, title, project_id)
  VALUES ('bbbbbbbb-0000-4000-a000-00000000000a', 'x', 'bbbbbbbb-0000-4000-a000-0000000000b2');
  RAISE 'a task was linked to another tenant''s project';
EXCEPTION WHEN check_violation THEN NULL;
END
$$;

DO $$
BEGIN
  INSERT INTO tasks (tenant_id, title, assignee_id)
  VALUES ('bbbbbbbb-0000-4000-a000-00000000000a', 'x', 'bbbbbbbb-0000-4000-a000-0000000000b1');
  RAISE 'a task was assigned to another tenant''s user';
EXCEPTION WHEN check_violation THEN NULL;
END
$$;

DO $$
BEGIN
  UPDATE tasks SET project_id = 'bbbbbbbb-0000-4000-a000-0000000000b2'
   WHERE id = 'bbbbbbbb-0000-4000-a000-0000000000a3';
  RAISE 'a task was moved to another tenant''s project';
EXCEPTION WHEN check_violation THEN NULL;
END
$$;

DO $$
BEGIN
  UPDATE projects SET manager_id = 'bbbbbbbb-0000-4000-a000-0000000000b1'
   WHERE id = 'bbbbbbbb-0000-4000-a000-0000000000a2';
  RAISE 'a project got another tenant''s manager';
EXCEPTION WHEN check_violation THEN NULL;
END
$$;

DO $$
BEGIN
  INSERT INTO project_members (project_id, user_id)
  VALUES ('bbbbbbbb-0000-4000-a000-0000000000a2', 'bbbbbbbb-0000-4000-a000-0000000000b1');
  RAISE 'another tenant''s user joined this project';
EXCEPTION WHEN check_violation THEN NULL;
END
$$;

DO $$
BEGIN
  INSERT INTO notifications (tenant_id, user_id, title, message, type)
  VALUES ('bbbbbbbb-0000-4000-a000-00000000000a', 'bbbbbbbb-0000-4000-a000-0000000000b1', 't', 'm', 'info');
  RAISE 'a notification was delivered across tenants';
EXCEPTION WHEN check_violation THEN NULL;
END
$$;

-- Same-tenant links still work.
INSERT INTO tasks (tenant_id, title, project_id, assignee_id) VALUES
  ('bbbbbbbb-0000-4000-a000-00000000000a', 'ok', 'bbbbbbbb-0000-4000-a000-0000000000a2', 'bbbbbbbb-0000-4000-a000-0000000000a1');

ROLLBACK;
