# Tenant isolation

Tenants are separated in three layers. Only the first existed before
`scripts/08-tenant-isolation.sql`.

| Layer | Where | Holds for `service_role` (the API's key)? |
| --- | --- | --- |
| 1. Every query filters `tenant_id`, and `TenantGuard` checks the `x-tenant-id` header against the caller's profile | NestJS services and guards | Yes, but only as long as no query forgets it |
| 2. Same-tenant triggers: a task, project, member or notification cannot link to another tenant's project or user | `enforce_same_tenant()` in the database | Yes. Triggers are not bypassed by any role |
| 3. Row level security policies keyed on `current_tenant_id()` | the database | No. `service_role` bypasses row level security by design |

## How the policies work

`current_tenant_id()` returns the tenant of the session, taken from
`app.tenant_id` (`SET LOCAL app.tenant_id = '<uuid>'` on a direct connection) or
from the `tenant_id` claim of the token PostgREST verified. Unset, empty or
malformed, it returns `NULL`, and a policy comparing against `NULL` matches no
row. A session that does not say who it is sees and changes nothing.

`USING` and `WITH CHECK` use the same expression, so a role under the policies
cannot read another tenant's rows, change them, insert into another tenant, or
move one of its own rows across.

## How the API uses it

`SupabaseService` has two connections:

- `client`, used by nearly every service. After `TenantGuard` has checked the
  caller against the tenant it creates a short-lived token (`role =
  authenticated`, `sub` = user, `tenant_id`) signed with `SUPABASE_JWT_SECRET`,
  and `DatabaseScopeInterceptor` runs the handler with a client that sends it.
  PostgREST verifies the token and runs the query as `authenticated`, so the
  policies apply. A query that forgets `.eq("tenant_id")` still only sees the
  caller's tenant. Outside a tenant request `client` throws rather than falling
  back to the service role.
- `admin`, the service role, which bypasses row level security. It is used only
  where there is no single tenant: signing in, authenticating a token (the
  profile lookup), the Supabase auth admin API, the platform administrator's
  tenant management, and `TenantGuard`'s own tenant lookup.

Without `SUPABASE_JWT_SECRET` and `SUPABASE_ANON_KEY` the API runs everything
as the service role (as before), logs a warning at start-up, and the database
does not enforce anything for it. Those two values have to be set in each
deployment for layer 3 to be active; setting them is the one operational step
this change needs. `scripts/09-authenticated-role-grants.sql` gives the
`authenticated` role the table privileges it needs.

The token lives for two minutes, so a request that outlasts it fails closed.

## What is still not covered

- A deployment without the two environment variables above.
- The `admin` paths: they are few and listed above, and are still filtered by
  `tenant_id` in code where a tenant is involved.
- Realtime: the socket gateway authenticates through `admin` and joins rooms by
  the verified token's tenant; it does not query tenant tables as the user.

## Tests

`backend/test/rls.integration.spec.ts` runs the real API against PostgreSQL 16 and
PostgREST in the `Row level security` CI job. Besides the HTTP flows it runs
queries that deliberately have no tenant filter (a read, an update, a delete and
an insert into another tenant) and asserts the database still confines them. It
fails when `SUPABASE_JWT_SECRET` is unset, which shows what enforces the
isolation.

`.github/check-tenant-isolation.sql` runs in the `Database schema` CI job, after
the scripts have been applied twice. It creates a role that does not bypass row
level security and asserts, with real SQL, that tenant A cannot read, update,
delete or insert into tenant B, that a missing or malformed tenant sees nothing,
and that every cross-tenant link is refused for every role. Everything is rolled
back.
