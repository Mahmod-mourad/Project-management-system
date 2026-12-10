-- The API removes an account by removing its sign-in, and the sign-in service
-- does that with only its own schema on the search path. Every trigger the
-- cascade reaches has to work from there. Nothing is kept.
BEGIN;

INSERT INTO auth.users (id) VALUES
  ('aaaaaaaa-0000-4000-a000-000000000001'),
  ('aaaaaaaa-0000-4000-a000-000000000002');
INSERT INTO public.tenants (id, name) VALUES ('aaaaaaaa-0000-4000-a000-000000000009', 'Removal check');
INSERT INTO public.profiles (id, tenant_id, email, full_name, role)
SELECT id, 'aaaaaaaa-0000-4000-a000-000000000009', id || '@example.com', 'Check', 'admin'
FROM auth.users WHERE id::text LIKE 'aaaaaaaa-%';

SET LOCAL search_path = auth;

DELETE FROM auth.users WHERE id = 'aaaaaaaa-0000-4000-a000-000000000001';

DO $$
BEGIN
  DELETE FROM auth.users WHERE id = 'aaaaaaaa-0000-4000-a000-000000000002';
  RAISE 'the last administrator was removed';
EXCEPTION WHEN check_violation THEN
  NULL;
END
$$;

-- Removing a tenant takes its sign-ins with it, last administrator included.
SET LOCAL search_path = public;
SELECT delete_tenant('aaaaaaaa-0000-4000-a000-000000000009');
DO $$
BEGIN
  IF EXISTS (SELECT 1 FROM auth.users WHERE id::text LIKE 'aaaaaaaa-%') THEN
    RAISE 'a sign-in outlived its tenant';
  END IF;
END
$$;

ROLLBACK;
