# Project Management System

[![Build & Test](https://github.com/Mahmod-mourad/Project-management-system/actions/workflows/build.yml/badge.svg)](https://github.com/Mahmod-mourad/Project-management-system/actions/workflows/build.yml)

A multi-tenant project management application: a Next.js frontend and a NestJS API in one pnpm
workspace, with Supabase for the database and authentication.

[![Next.js](https://img.shields.io/badge/Next.js-16-black?logo=next.js&logoColor=white)](https://nextjs.org)
[![NestJS](https://img.shields.io/badge/NestJS-10-E0234E?logo=nestjs&logoColor=white)](https://nestjs.com)
[![TypeScript](https://img.shields.io/badge/TypeScript-5-blue?logo=typescript&logoColor=white)](https://typescriptlang.org)
[![PostgreSQL](https://img.shields.io/badge/Supabase-PostgreSQL-3ECF8E?logo=supabase&logoColor=white)](https://supabase.com)
[![JWT](https://img.shields.io/badge/auth-JWT-000000?logo=jsonwebtokens)](https://jwt.io)
[![Socket.IO](https://img.shields.io/badge/real--time-Socket.IO-010101?logo=socket.io)](https://socket.io)
[![Jest](https://img.shields.io/badge/tests-Jest-C21325?logo=jest&logoColor=white)](https://jestjs.io)

Everything described here is implemented. Every screen is backed by an endpoint that exists, and
every endpoint is backed by a table the setup scripts create.

---

## Android app (Kotlin, Jetpack Compose)

A native Android client for the same API lives in [`android/`](android/). It shows what the API returns and never decides a permission or a price itself.

- **Screens:** sign in, startup checks, dashboard, projects (list, detail, create, edit), my tasks (search, create, edit), notifications, profile and account.
- **Stack:** Kotlin, Jetpack Compose, Hilt, Room, Retrofit and OkHttp, DataStore, Gradle convention plugins.
- **Architecture:** one Gradle module per feature, with `ui`, `presentation`, `usecase`, `domain` and `data` layers inside each. The layer rules run as unit tests with Konsist, so a wrong import fails the build.
- **Offline:** lists and details keep a local copy in Room and show it first, then refresh.
- **Tests:** 49 test files: unit tests, plus screenshot tests with Roborazzi in light, dark and 200% font size.
- **CI:** [`android.yml`](.github/workflows/android.yml) runs Detekt, ktlint, the layer rules, unit tests, screenshot checks, Android lint, a release build with R8, and checks that every module has a committed lockfile.

| Dashboard | Projects | My tasks (dark) |
|---|---|---|
| ![Dashboard](docs/screenshots/android/dashboard_loaded_light.png) | ![Projects](docs/screenshots/android/projects_list_light.png) | ![My tasks](docs/screenshots/android/tasks_list_dark.png) |

These are renders from the screenshot tests, with fixture data, not photos of a phone.

**Status:** it is not on Google Play. The release build was run on an emulator against a local API, never on a real phone and never against an HTTPS server. The plan and what is still open: [docs/android-plan.md](docs/android-plan.md). To build it: `cd android && ./gradlew assembleDebug`.

---

## Screenshots

Logged in with the demo account, against the seeded database — 6 users, 8 projects, 28 tasks and
a live notification inbox.

### Dashboard

![Dashboard](docs/screenshots/dashboard.png)

*Project and task counts, completion rate, overdue tasks, and per-status/per-project breakdowns.*

### Projects

![Projects](docs/screenshots/projects.png)

*All 8 seeded projects — search, status filter, and every lifecycle state from planning to cancelled.*

### Project detail

![Project detail](docs/screenshots/project-detail.png)

*One project's stats, team, and its task board.*

### Tasks

![Tasks](docs/screenshots/tasks.png)

*The task board across to do, in progress, in review and completed — 28 tasks with priority and due dates.*

### Users

![Users](docs/screenshots/users.png)

*The 6 tenant users — admins, managers and members.*

### Notifications

![Notifications](docs/screenshots/notifications.png)

*Assignment alerts, project updates and overdue warnings — the inbox the triggers in `scripts/03-notifications.sql` populate.*

### Sign in

![Sign in](docs/screenshots/login.png)

*The demo login screen — accounts are created by an administrator, there is no public sign-up.*

---

## Status

| | |
| --- | --- |
| Frontend | `pnpm build` passes — 10 routes, lint and `tsc --noEmit` clean |
| Backend | `pnpm --filter erp-backend build` passes, lint clean |
| Unit tests | 105 frontend across 7 suites, 142 backend across 16 (the backend ones run on an in-memory stand-in for Supabase, not a real database) |
| Schema | `scripts/` applies cleanly to an empty PostgreSQL, twice over — checked in CI |
| End to end | Sign-in, projects, tasks, users and the authorization rules exercised against a local Supabase |
| Integration / E2E suites | Written; need a running API, so they are not in CI |
| Deployment | No functional public demo. A frontend preview exists on Vercel, but the API has no host; use the local run guide below |

## What it does

A tenant is a company. Everyone signs in to exactly one, and every query is scoped to it.

- **Dashboard** — project and task counts, completion rate, overdue tasks, status breakdowns
- **Projects** — list with search and status filter, create, edit, per-project stats, and a team
- **Project detail** — one project's stats and its task board
- **Tasks** — a board across to do, in progress, in review and completed, filterable by priority.
  Each card carries a status control that moves it to another column; the board updates from the
  API's response, and a failed move leaves the card where it was
- **Users** — everyone in the tenant. Administrators add, edit and remove; everyone else can edit
  their own row and nothing else
- **Tenants** — every tenant on the platform, with counts. Platform administrators only
- **Profile** — your own details
- **Settings** — the tenant you belong to, and its usage

An earlier version of this repository shipped seven more screens — companies, inventory, invoices,
sales, HR, reports and subscriptions. Between them they made zero API calls across 4,165 lines:
each rendered a hardcoded array. They were removed rather than left looking real. The backend has
never had a module for any of them.

## Stack

**Frontend** — Next.js 16 (App Router), React 19, TypeScript, Tailwind, Radix UI, Socket.IO client
**Backend** — NestJS 10, TypeScript, Passport/JWT, `@supabase/supabase-js`, class-validator
**Data** — PostgreSQL, through Supabase's REST endpoint. The API opens no database connection of
its own
**Tooling** — pnpm workspace, Jest, React Testing Library, Docker, GitHub Actions

## Getting started

Node.js 22 or newer, and pnpm 11 — `corepack enable` picks up the version pinned in
`package.json`.

### 1. A database

The API talks to Supabase. Locally that is the Supabase CLI, which runs the whole stack in Docker:

```bash
npx supabase init
npx supabase start        # prints the API URL and the service role key
```

A hosted Supabase project works the same way; take the URL and service role key from its settings.

### 2. The schema

`scripts/` holds seven SQL files (`01` to `07`), applied in order:

```bash
export DATABASE_URL=postgresql://postgres:postgres@127.0.0.1:54322/postgres
make db-apply
```

PostgREST reads the schema once at startup, so tables created after Supabase is
already running are invisible to it until you tell it to look again:

```bash
psql "$DATABASE_URL" -c "NOTIFY pgrst, 'reload schema';"
```

Without that, every request answers `PGRST205 — could not find the table`, which
looks exactly like the schema not having been applied.

`04-seed-demo-data.sql` seeds one tenant with six accounts, all with the password `DemoPassword123!`:

| Account | Role |
| --- | --- |
| `admin@demo.localhost` | tenant administrator, and platform administrator |
| `member@demo.localhost` | member |
| `sara@demo.localhost` | manager (Design) |
| `omar@demo.localhost` | member (Engineering) |
| `laila@demo.localhost` | manager (Marketing) |
| `youssef@demo.localhost` | manager (Engineering) |

The seeded ids are readable but still valid version 4 UUIDs — the `4` and `a` in
the middle groups are load-bearing. `11111111-1111-1111-1111-111111111111` is not
a UUID by RFC 4122; PostgreSQL stores it happily and the API's validators then
reject it.

There is no sign-up screen, and no public endpoint that creates one — see
[SECURITY.md](SECURITY.md) for why. A tenant's first administrator comes from SQL; every account
after that is added by an administrator from the Users screen.

### 3. The applications

```bash
pnpm install

cp .env.example .env.local                 # NEXT_PUBLIC_API_URL
cp backend/.env.example backend/.env       # Supabase URL, service role key, JWT secret

pnpm dev                                   # frontend on :3000
pnpm --filter erp-backend start:dev        # API on :3001, docs at /api/docs
```

With Docker instead — the database still has to be up separately:

```bash
docker compose up -d --build
```

## Tests

```bash
pnpm test              # frontend unit tests
pnpm test:ci           # the same, with the coverage gate
pnpm test:backend      # NestJS specs
pnpm test:integration  # needs the API running
```

Unit tests and the schema check are what CI runs. The suites in `__tests__/integration/` and
`__tests__/e2e/` make real HTTP calls, so they need the stack up first.

Coverage thresholds are per file, on the modules that are actually covered — `lib/api-client.ts`,
`lib/validators.ts` and `components/auth/auth-provider.tsx` — rather than a repo-wide number the
suite could not meet. Raise them as tests are added.

Backend specs run from `backend/` with ts-jest: the SWC transform Next.js uses at the root does not
enable the decorator metadata NestJS depends on.

## Layout

```text
app/                 Next.js App Router routes
components/          UI components, grouped by feature
hooks/               data-fetching hooks, one per resource
lib/                 API client, types, validators, helpers
backend/src/         NestJS modules: auth, tenant, user, project, task, notification
scripts/             the SQL that builds the database, in order
__tests__/           unit tests; integration/ and e2e/ run separately
.github/workflows/   build, lint, test, and apply the schema
```

## Naming

The product is the Project Management System. The backend workspace package is still called
`erp-backend` (hence `pnpm --filter erp-backend`) because renaming it would break the scripts, the
Dockerfile and the Render build; it is a package name, not a second product.

## More

- [ARCHITECTURE.md](ARCHITECTURE.md) — how a request travels, and why the pieces are arranged this way
- [SECURITY.md](SECURITY.md) — the tenant boundary, and the holes that used to be in it
- [LICENSE](LICENSE) — MIT

## License

[MIT](LICENSE) © 2026 Mahmoud Mourad.
