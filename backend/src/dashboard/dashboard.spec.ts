import { INestApplication } from "@nestjs/common"
import { JwtService } from "@nestjs/jwt"
import request from "supertest"

import { id, startApp } from "../../test/app"
import { FakeSupabase } from "../../test/fake-supabase"

const OURS = id(1)
const THEIRS = id(2)
const ME = id(10)
const OTHER = id(20)

describe("dashboard summary", () => {
  let app: INestApplication
  let db: FakeSupabase

  beforeAll(async () => {
    db = new FakeSupabase()
    app = await startApp(db)
  })
  afterAll(async () => app?.close())

  const ago = (days: number) => new Date(Date.now() - days * 86_400_000).toISOString().slice(0, 10)
  const task = (n: number, tenant: string, over: object = {}) => ({
    id: id(100 + n),
    tenant_id: tenant,
    title: `t${n}`,
    status: "todo",
    assignee_id: null,
    due_date: null,
    ...over,
  })

  beforeEach(() => {
    db.tables = {
      tenants: [
        { id: OURS, status: "active" },
        { id: THEIRS, status: "active" },
      ],
      profiles: [
        { id: ME, tenant_id: OURS, role: "member", is_platform_admin: false },
        { id: OTHER, tenant_id: THEIRS, role: "member", is_platform_admin: false },
      ],
      projects: [
        { id: id(60), tenant_id: OURS, status: "in_progress" },
        { id: id(61), tenant_id: OURS, status: "completed" },
        { id: id(62), tenant_id: THEIRS, status: "in_progress" },
      ],
      tasks: [
        task(1, OURS, { assignee_id: ME, due_date: ago(3) }),
        task(2, OURS, { assignee_id: ME, due_date: ago(-3) }),
        task(3, OURS, { status: "completed", assignee_id: ME, due_date: ago(5) }),
        task(4, OURS, { status: "cancelled", due_date: ago(5) }),
        task(5, OURS, { due_date: ago(1) }),
        // another tenant's work must never be counted
        task(6, THEIRS, { assignee_id: ME, due_date: ago(9) }),
        task(7, THEIRS),
      ],
    }
  })

  const summary = (as = ME, tenant = OURS) =>
    request(app.getHttpServer())
      .get("/api/v1/dashboard/summary")
      .set("Authorization", `Bearer ${app.get(JwtService).sign({ sub: as })}`)
      .set("x-tenant-id", tenant)

  it("counts only this tenant, treating finished tasks as neither open nor overdue", async () => {
    const { body } = await summary().expect(200)

    expect(body).toEqual({
      projects: { total: 2, inProgress: 1, completed: 1 },
      tasks: { total: 5, open: 3, completed: 1, overdue: 2 },
      myTasks: { open: 2, overdue: 1 },
    })
  })

  it("shows the other tenant its own numbers, not ours", async () => {
    const { body } = await summary(OTHER, THEIRS).expect(200)

    expect(body.tasks).toEqual({ total: 2, open: 2, completed: 0, overdue: 1 })
    expect(body.projects.total).toBe(1)
  })

  it("refuses a tenant header that is not the caller's", async () => {
    await summary(ME, THEIRS).expect(403)
  })

  it("answers a failed count as a failure, not as zeros", async () => {
    db.failNextRead("projects", { code: "XX000", message: "down" })
    await summary().expect(500)
  })
})
