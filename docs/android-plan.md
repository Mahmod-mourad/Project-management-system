# Android app plan

Native Android client (Kotlin + Jetpack Compose) for the existing project and task
management system. The NestJS API stays the only backend. The app shows what the API
returns and never decides a permission or a calculation on its own.

Status: **plan approved with every recommendation in section 8.** Phase B (backend fixes), Phase 1
(foundation), Phase 2 (sign in, profile, account) and Phase 3 (lists, project detail, dashboard,
offline copies), Phase 4 (create and edit tasks and projects) and Phase 5 (notifications; push stays
after launch, D6) are merged, as is the part of Phase 6 that needs no server: the R8 release build
was run on an emulator (every flow, process death, change password, delete account), cold start
about 0.3 s there, a launcher icon of its own, clearer secondary buttons, touch targets and labels
checked on every screen. Phase 7's preparation is on `feat/android-store`: release signing from the
owner's key, the privacy policy link in the app, and the store texts and images in
[docs/store/](store/release.md).

Phases 6 and 7 still need, and only the owner can give:

- The API deployed on HTTPS (D7), with everything on `main`. The release run above used a temporary
  local build pointed at an `http` API; it has never talked to an HTTPS server.
- A run on a real phone, including TalkBack, which the emulator image does not have.
- The upload key, and a Google Play developer account (D9).
- The legal name, contact email, hosting region and retention period in the privacy policy, a check
  of its text, and a public address for it.
- A logo, if there is one. The icon is a placeholder checklist (the web's `icon.svg` is the v0 logo).

How to build and submit: [docs/store/release.md](store/release.md).

Paging 3 is not used: its types would leak into the plain-Kotlin domain layer, so lists load the
next page with `limit` and `offset`.

Still open:

- No crash reporting. It needs a library, so it needs a decision.
- From sections 3 and 4, in no phase yet: an all-tasks view with status tabs, avatars, an offline
  copy of the profile screen, and an unread count on the Alerts tab.
- The API does not revoke tokens: signing out or changing the password leaves issued tokens valid,
  and `POST /auth/refresh` keeps extending them. Needs a backend change of its own.
- `POST /auth/delete-account` removes the profile before the sign-in, so a failure in between leaves
  a sign-in nobody can remove. A database error while checking a token answers 401, which signs the
  user out.
- `avatar_url` accepts any text and the web loads it as an image, so a member can point it at their
  own server and see the IP address of whoever opens the users page. Needs a backend change.
- `GET /users` gives every signed-in member the email, phone, department and role of all colleagues.
  The app's pickers only need id and name. Needs a decision, then a backend change of its own.
- Any member can create a task assigned to a colleague, so can write the text of that colleague's
  notifications, as often as they like. The notification socket trusts the token without checking
  the database (it sends nothing today).
- Forms, lower priority: if a save reaches the server but its answer is lost, and the field is then
  put back before retrying, the retry does not send it. A team saved from the app replaces the whole
  team, including people someone else added while the form was open. A description over 20,000
  characters is not kept if Android kills the app mid-edit.
- App, lower priority: no retry for the organisation card alone, Keystore work on the main thread,
  no `FLAG_SECURE` decision. Search returns the first 30 matches only and does not survive process
  death. TalkBack is not told when search results or an error appear. Saved text can stay in the
  database file's free space after sign-out (private app storage only).

## 1. The system today

| Part | What it is |
| --- | --- |
| Web | Next.js, 9 pages, talks only to the API |
| API | NestJS 10, prefix `/api/v1`, Swagger at `/api/docs`, port 3001 |
| Data | Supabase (Postgres + Auth). The API uses the service role key |
| Auth | The API signs its own JWT, 7 days by default |
| Tenancy | One tenant per user. `x-tenant-id` header is checked against the profile |
| Roles | `admin`, `manager`, `member`, plus the `is_platform_admin` flag |
| Hosting | **No deployed API** |

## 2. API contract the app will use

- Success bodies are raw rows or arrays. No envelope, no paging.
- Errors are `{ statusCode, message, error }`. `message` is a string or a list of strings.
- Requests need `Authorization: Bearer <token>`. Everything except `/auth/*` and
  `/tenants/*` also needs `x-tenant-id`.
- Unknown body fields are rejected with 400.
- `start_date`, `end_date`, `due_date` are `YYYY-MM-DD`. `created_at` is a timestamp.
- Enums: project status `planning | in_progress | on_hold | completed | cancelled`,
  task status `todo | in_progress | in_review | completed | cancelled`,
  priority `low | medium | high | urgent`.

| Endpoint | Notes on the shape |
| --- | --- |
| `POST /auth/login` | `access_token` + `user {id, email, full_name, tenant_id, role, is_platform_admin}` |
| `GET /auth/profile` | Full profile row |
| `POST /auth/refresh` | Needs a still-valid token. Returns `access_token` |
| `GET /projects` | Row + `tasks: [{count}]` + `team_members: [{user}]` |
| `GET /projects/:id` | Row + full task rows (no assignee) + team with avatar |
| `GET /projects/:id/stats` | camelCase: `totalTasks, completedTasks, teamMembers, completionRate` |
| `POST`, `PATCH /projects` | Bare row, no joins. `team_member_ids` replaces the whole team |
| `GET /tasks?project_id=` | Row + `project {id, name}` + `assignee {id, full_name, email}` |
| `GET /tasks/:id` | Same, assignee includes avatar |
| `POST`, `PATCH`, `DELETE /tasks` | Bare row or `{message}` |
| `GET /users` | Public profile columns. Needed for the assignee picker |
| `PATCH /users/:id` | Own row, or any row for an admin |
| `GET /notifications` | All of the caller's notifications |
| `PATCH /notifications/:id/read`, `POST /notifications/mark-all-read` | |
| `GET /tenants/:id`, `/stats` | Own tenant |

## 3. Screens: web to app

| Web screen | Endpoints | In app v1 |
| --- | --- | --- |
| Login | `POST /auth/login` | Yes |
| Dashboard | Computed in the browser from all projects and tasks | Yes, after `GET /dashboard/summary` exists |
| Projects list | `GET /projects` | Yes |
| Project detail | `GET /projects/:id`, `/stats` | Yes |
| Create / edit project | `POST`, `PATCH /projects` | Yes, admin and manager (decision D2) |
| Tasks board | `GET /tasks`, `PATCH /tasks/:id` | Yes, as status tabs. Side-by-side columns do not fit a phone |
| Create / edit task | `POST`, `PATCH /tasks` | Yes, with an assignee picker (the web has none, the API supports it) |
| Notifications | `/notifications` | Yes |
| Profile | `GET /auth/profile`, `PATCH /users/:id` | Yes |
| Settings (tenant info) | `GET /tenants/:id`, `/stats` | Yes, read only, inside Profile |
| Users management | `/users` | No, stays on the web (D1) |
| Tenants (platform admin) | `/tenants` | No, stays on the web |

## 4. Backend gaps

Backend changes go in their own PR and stay backward compatible with the web app.

### 4.1 Security and correctness, fix before the app ships

1. **Cross-tenant references.** `project_id`, `assignee_id` (tasks) and `manager_id`
   (projects) are never checked against the caller's tenant. The database only checks
   that the row exists. Someone who knows an id from another tenant can read that
   user's name and email through the task join, or put a task inside another tenant's
   project, which shows in their project detail.
2. **No role checks on projects and tasks.** Any member can edit or delete any project
   or task in the tenant. Only `/users` checks roles.
3. **No rate limit** on login.
4. **Logout does not revoke anything.** The API's JWT stays valid until it expires, and
   `auth.admin.signOut` is given a user id where it expects a token.
5. **Suspended tenant.** Login succeeds, then every call returns 401. The app would
   loop back to login with no explanation. Login should refuse with a clear message.
6. **Database errors become 500.** Examples: end date before start date, updating an
   id that does not exist, `team_member_ids: null`. The app needs 400 / 404 / 409.
7. **Email change is half done.** `PATCH /users/:id` updates the profile email but not
   the sign-in email. The app will show email as read only until this is fixed.

### 4.2 Needed by the app

| Gap | Why | Phase |
| --- | --- | --- |
| `GET /app-config` with `minSupportedVersion` | Force old installs to update | 1 |
| Paging, search and filters on `/tasks`, `/projects`, `/notifications` | Lists return everything, and Supabase caps a response at 1000 rows without saying so | 3 |
| `assignee_id` filter on `/tasks` | "My tasks" is the main mobile screen | 3 |
| `GET /dashboard/summary` | Counts and "overdue" must come from the server, not the phone's clock | 3 |
| Account deletion | See D4 | 2 |
| Change password / reset | Neither exists. An admin cannot reset one through the API either | D5 |
| Push notifications | Needs device token storage and Firebase | D6 |

Paging must be opt in (for example only when `limit` is sent) so the web keeps working.

### 4.3 Notes, no change planned

- Notifications are written by database triggers, so the socket gateway never emits.
  The app refreshes on open and on pull instead of using Socket.IO.
- No upload endpoint. `avatar_url` is a plain string, so the app only displays avatars.

## 5. App design

- **Location:** `android/` inside this repository (D8).
- **Modules:** `app`, `build-logic`, `core/{common,network,database,datastore,designsystem,testing}`,
  `feature/{auth,dashboard,projects,tasks,notifications,profile}`, `konsist-test`.
- **Layers in each feature:** `ui → presentation → usecase → domain ← data`, enforced by Konsist.
- **State:** one `StateFlow<UiState>` per ViewModel with loading, empty, error, success.
- **Session:** token encrypted with an Android Keystore key. Refresh on app start when
  the token is more than a day old. Any 401 clears the session and all cached data.
- **Offline:** Room cache for reading. Edits need a connection in v1 and fail with a
  clear message. The cache is cleared on logout.
- **Theme:** Material 3, light and dark, from the web tokens (primary cyan
  `oklch(0.55 0.15 200)`, secondary blue `oklch(0.6 0.2 260)`). Contrast is checked.
- **Strings:** English only, all in `strings.xml`.
- **Build:** `minSdk 26` (proposed). Other versions are taken from current docs in Phase 1.
  The debug build may call `http://10.0.2.2:3001/api/v1`. Release is HTTPS only.

### Libraries (approving this plan approves this list)

Compose + Material 3, Navigation Compose, Hilt, Coroutines, Retrofit + OkHttp,
kotlinx.serialization, Room, Paging 3, DataStore, Coil. Tooling and tests: Detekt,
ktlint, Konsist, Kover, JUnit, Turbine, MockWebServer, Roborazzi.

Anything else, including crash reporting and Firebase, is asked for separately.

## 6. Phases

| Phase | Content | Done when |
| --- | --- | --- |
| 0 | This document | Approved |
| B | Backend PR: section 4.1 items 1, 2, 3, 5, 6, with tests | Merged, web still works |
| 1 | Gradle setup, core modules, theme, lint and architecture checks, CI, `app-config` | App opens, calls the API, CI green on a PR |
| 2 | Login, secure session, profile, logout, account deletion | Works on the emulator against the real local API |
| 3 | My tasks, projects, project detail, dashboard, paging, search, offline cache | Last data shows with no network |
| 4 | Create and edit tasks, change status, assign, create and edit projects | A double tap never creates two records, errors are readable |
| 5 | Notifications (and push if D6 is yes) | Tapping a notification opens its task or project |
| 6 | R8, release build on HTTPS, accessibility, icon, splash, performance, real device | Release gate passes |
| 7 | Keystore (made and kept by the owner), privacy policy, Data safety form, store listing, testing tracks | Live on Google Play |

Phase 6 cannot start without a deployed HTTPS API.

## 7. Running the backend locally

Needs Docker running, Node 22+, pnpm.

```bash
npx supabase start                      # prints the API URL and service role key
export DATABASE_URL=postgresql://postgres:postgres@127.0.0.1:54322/postgres
make db-apply
psql "$DATABASE_URL" -c "NOTIFY pgrst, 'reload schema';"
cp backend/.env.example backend/.env    # owner fills in the values
pnpm install
pnpm --filter erp-backend start:dev
```

Demo accounts come from `scripts/04-seed-demo-data.sql` and are listed in the README.

### Machine check

| Item | State |
| --- | --- |
| JDK 17, Android SDK (android-37), `Pixel_7` emulator | Present, emulator not booted yet |
| Docker, Node, pnpm, psql | Present, Docker daemon not checked |
| `backend/.env` | Missing |
| `ktlint` | Missing (`brew install ktlint`) |
| `adb` | In the SDK, not on `PATH` |

## 8. Open decisions

| # | Question | Recommendation |
| --- | --- | --- |
| D1 | Who uses the app? | All tenant members (admin, manager, member). User and tenant management stay on the web |
| D2 | Who can change projects and tasks? | Projects: admin and manager create, edit, delete. Tasks: everyone creates and edits, admin and manager delete. The web must hide the same buttons |
| D3 | Package name (cannot change after first upload) | `com.rafqio.projects` |
| D4 | Account deletion | The app has no sign-up, so Google's rule may not apply, but its text does not clearly cover admin-created accounts. Add a "delete my account" endpoint and screen anyway, blocked for the last admin |
| D5 | Password change in v1? | Yes, change password in Profile. Email reset later, it needs an email service |
| D6 | Push notifications in v1? | No. In-app list first, push after launch |
| D7 | Where will the API be hosted? | A host that keeps a process running (Render, config already in `render.yaml`) plus hosted Supabase. Free plans sleep, so use a paid one for real users |
| D8 | App folder or separate repository? | `android/` in this repository |
| D9 | Google Play account | Open one now. New personal accounts need a closed test (12 testers, 14 days) before production. Organization accounts do not, so register as Rafqio if possible. Confirm in Play Console |
| D10 | Commits | The playbook says commit and push each branch, the Android pack says never commit. Follow the playbook. PRs only with approval |

## References

- [Google Play account deletion requirements](https://support.google.com/googleplay/android-developer/answer/13327111)
- [Closed testing rule, third-party summary](https://appinstitute.com/google-play-closed-testing-12-testers/)
