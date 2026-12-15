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

## What is not done

The API still connects as `service_role`, so layer 3 does not protect the API's
own queries yet; it protects every other path (`anon`/`authenticated` keys, a
future reporting role, an accidental exposure). Making a missed `.eq("tenant_id")`
fail safe in the API itself means running each request as a role that obeys the
policies with the tenant set for that request. PostgREST through supabase-js
cannot open a transaction to `SET LOCAL`, so that needs either a per-request
signed token that PostgREST verifies, or a direct database connection with a
transaction per request. It changes how the backend talks to the database and
is left as a separate decision.

## Tests

`.github/check-tenant-isolation.sql` runs in the `Database schema` CI job, after
the scripts have been applied twice. It creates a role that does not bypass row
level security and asserts, with real SQL, that tenant A cannot read, update,
delete or insert into tenant B, that a missing or malformed tenant sees nothing,
and that every cross-tenant link is refused for every role. Everything is rolled
back.
