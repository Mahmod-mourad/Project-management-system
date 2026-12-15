-- The roles a Supabase project has, for the CI job that runs PostgREST against a
-- plain PostgreSQL. Applied before scripts/*.sql so their role-guarded grants
-- take effect. Not part of the application.
CREATE ROLE anon NOLOGIN;
CREATE ROLE authenticated NOLOGIN;
CREATE ROLE service_role NOLOGIN BYPASSRLS;
CREATE ROLE authenticator LOGIN PASSWORD 'postgres' NOINHERIT;
GRANT anon, authenticated, service_role TO authenticator;
