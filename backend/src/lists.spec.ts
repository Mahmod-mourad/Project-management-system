import { INestApplication, ValidationPipe } from "@nestjs/common"
import { JwtService } from "@nestjs/jwt"
import { Test } from "@nestjs/testing"
import request from "supertest"

import { FakeSupabase } from "../test/fake-supabase"
import { AppModule } from "./app.module"
import { SupabaseService } from "./supabase/supabase.service"

const id = (n: number) => `00000000-0000-4000-a000-${String(n).padStart(12, "0")}`

const OURS = id(1)
const THEIRS = id(2)
const ME = id(10)
const COLLEAGUE = id(11)

describe("paged lists and the dashboard", () => {
  let app: INestApplication
  let db: FakeSupabase

  const task = (n: number, over: object = {}) => ({
    id: id(100 + n),
    tenant_id: OURS,
    title: `Task ${n}`,
    status: "todo",
    assignee_id: ME,
    due_date: null,
    ...over,
  })

  function seed() {
    db.tables = {
      tenants: [{ id: OURS, status: "active" }],
      profiles: [{ id: ME, tenant_id: OURS, role: "member", email: "me@example.com", is_platform_admin: false }],
      projects: [
        { id: id(30), tenant_id: OURS, name: "Website", status: "in_progress" },
        { id: id(31), tenant_id: OURS, name: "Mobile app", status: "completed" },
        { id: id(32), tenant_id: THEIRS, name: "Website of others", status: "in_progress" },
      ],
      tasks: [
        task(1, { due_date: "2000-01-01" }),
        task(2, { title: "Write 100% of docs", status: "completed", due_date: "2000-01-01" }),
        task(3, { assignee_id: COLLEAGUE, status: "in_progress", due_date: "2999-01-01" }),
        task(4, { assignee_id: COLLEAGUE, status: "cancelled", due_date: "2000-01-01" }),
        task(5, { tenant_id: THEIRS, due_date: "2000-01-01" }),
      ],
      project_members: [],
      notifications: [
        { id: id(200), tenant_id: OURS, user_id: ME, title: "First" },
        { id: id(201), tenant_id: OURS, user_id: COLLEAGUE, title: "Not mine" },
        { id: id(202), tenant_id: OURS, user_id: ME, title: "Second" },
        { id: id(203), tenant_id: THEIRS, user_id: ME, title: "Other organisation" },
        { id: id(204), tenant_id: OURS, user_id: ME, title: "Third" },
      ],
    }
  }

  beforeAll(async () => {
    process.env.SUPABASE_URL ??= "https://placeholder.supabase.co"
    process.env.SUPABASE_SERVICE_ROLE_KEY ??= "placeholder-service-role-key"
    process.env.JWT_SECRET ??= "test-secret"

    db = new FakeSupabase()
    const moduleRef = await Test.createTestingModule({ imports: [AppModule] })
      .overrideProvider(SupabaseService)
      .useValue(db)
      .compile()

    app = moduleRef.createNestApplication()
    app.setGlobalPrefix("api/v1")
    app.useGlobalPipes(new ValidationPipe({ whitelist: true, forbidNonWhitelisted: true, transform: true }))
    // Bound to the address supertest calls: a port free on every address can still
    // be another program's on 127.0.0.1, which then answers instead.
    await app.listen(0, "127.0.0.1")
  })

  afterAll(async () => {
    await app?.close()
  })

  beforeEach(seed)

  const get = (path: string) =>
    request(app.getHttpServer())
      .get(`/api/v1${path}`)
      .set("Authorization", `Bearer ${app.get(JwtService).sign({ sub: ME })}`)
      .set("x-tenant-id", OURS)

  const titles = async (path: string) => (await get(path).expect(200)).body.map((row: { title: string }) => row.title)
  const names = async (path: string) => (await get(path).expect(200)).body.map((row: { name: string }) => row.name)

  it("still returns every task when no limit is sent", async () => {
    expect(await titles("/tasks")).toHaveLength(4)
  })

  it("returns one page when a limit is sent", async () => {
    expect(await titles("/tasks?limit=2")).toEqual(["Task 1", "Write 100% of docs"])
    expect(await titles("/tasks?limit=2&offset=2")).toEqual(["Task 3", "Task 4"])
    expect(await titles("/tasks?limit=2&offset=4")).toEqual([])
  })

  it("filters by assignee and status", async () => {
    expect(await titles(`/tasks?assignee_id=${COLLEAGUE}`)).toEqual(["Task 3", "Task 4"])
    expect(await titles(`/tasks?assignee_id=${ME}&status=completed`)).toEqual(["Write 100% of docs"])
  })

  it("searches titles, treating wildcards as ordinary characters", async () => {
    expect(await titles("/tasks?q=100%25")).toEqual(["Write 100% of docs"])
    expect(await titles("/tasks?q=%25")).toEqual(["Write 100% of docs"])
    expect(await titles("/tasks?q=task%203")).toEqual(["Task 3"])
  })

  it("pages and searches projects inside the tenant only", async () => {
    expect(await names("/projects?q=web")).toEqual(["Website"])
    expect(await names("/projects?status=completed")).toEqual(["Mobile app"])
    expect(await names("/projects?limit=1&offset=1")).toEqual(["Mobile app"])
  })

  it.each(["limit=0", "limit=101", "limit=two", "offset=-1", "offset=1e21", "status=nope", "assignee_id=me"])(
    "refuses %s",
    async (query) => {
      await get(`/tasks?${query}`).expect(400)
    },
  )

  it("pages the caller's own notifications, and returns them all without a limit", async () => {
    expect(await titles("/notifications")).toEqual(["First", "Second", "Third"])
    expect(await titles("/notifications?limit=2")).toEqual(["First", "Second"])
    expect(await titles("/notifications?limit=2&offset=2")).toEqual(["Third"])
  })

  it.each(["limit=0", "limit=101", "offset=-1", "q=x"])("refuses %s on notifications", async (query) => {
    await get(`/notifications?${query}`).expect(400)
  })

  it("summarises the tenant and the caller's own work", async () => {
    const { body } = await get("/dashboard/summary").expect(200)

    expect(body).toEqual({
      projects: { total: 2, inProgress: 1, completed: 1 },
      tasks: { total: 4, open: 2, completed: 1, overdue: 1 },
      myTasks: { open: 1, overdue: 1 },
    })
  })

  // The app deletes its saved copy on a 404, so only a missing row may say it.
  it("answers a database failure while reading a project as a failure, not as not found", async () => {
    db.failNextRead("projects", { code: "57014", message: "statement timeout" })

    await get(`/projects/${id(30)}`).expect(500)
  })

  it("answers 404 for a project of another tenant", async () => {
    await get(`/projects/${id(32)}`).expect(404)
  })

  it("needs a signed-in caller for the summary", async () => {
    await request(app.getHttpServer()).get("/api/v1/dashboard/summary").expect(401)
  })
})
