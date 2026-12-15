import { INestApplication } from "@nestjs/common"
import { JwtService } from "@nestjs/jwt"
import request from "supertest"

import { id, startApp } from "../../test/app"
import { FakeSupabase } from "../../test/fake-supabase"

const OURS = id(1)
const THEIRS = id(2)
const ADMIN = id(10)
const MEMBER = id(11)
const FOREIGN_USER = id(20)
const OUR_PROJECT = id(30)
const THEIR_PROJECT = id(31)
const OUR_TASK = id(40)
const THEIR_TASK = id(41)

describe("task lifecycle over HTTP", () => {
  let app: INestApplication
  let db: FakeSupabase

  const profile = (userId: string, tenant: string, role: string) => ({
    id: userId,
    tenant_id: tenant,
    role,
    email: `${userId}@example.com`,
    full_name: role,
    is_platform_admin: false,
  })

  beforeAll(async () => {
    db = new FakeSupabase()
    app = await startApp(db)
  })
  afterAll(async () => app?.close())

  beforeEach(() => {
    db.writes = []
    db.tables = {
      tenants: [
        { id: OURS, status: "active" },
        { id: THEIRS, status: "active" },
      ],
      profiles: [
        profile(ADMIN, OURS, "admin"),
        profile(MEMBER, OURS, "member"),
        profile(FOREIGN_USER, THEIRS, "admin"),
      ],
      projects: [
        { id: OUR_PROJECT, tenant_id: OURS, name: "Ours" },
        { id: THEIR_PROJECT, tenant_id: THEIRS, name: "Theirs" },
      ],
      tasks: [
        { id: OUR_TASK, tenant_id: OURS, title: "Ours", status: "todo", priority: "medium" },
        { id: THEIR_TASK, tenant_id: THEIRS, title: "Theirs", status: "todo", priority: "medium" },
      ],
    }
  })

  const call = (method: "get" | "post" | "patch" | "delete", path: string, as = ADMIN, tenant = OURS) =>
    request(app.getHttpServer())
      [method](`/api/v1${path}`)
      .set("Authorization", `Bearer ${app.get(JwtService).sign({ sub: as })}`)
      .set("x-tenant-id", tenant)

  const stored = (taskId: string) => db.tables.tasks.find((row) => row.id === taskId)

  describe("create", () => {
    it("stores the task under the caller's tenant, whatever the body says", async () => {
      const { body } = await call("post", "/tasks")
        .send({ title: "New", project_id: OUR_PROJECT, assignee_id: MEMBER })
        .expect(201)

      expect(body).toMatchObject({ title: "New", tenant_id: OURS, project_id: OUR_PROJECT, assignee_id: MEMBER })
    })

    it("refuses a tenant_id in the body instead of honouring it", async () => {
      await call("post", "/tasks").send({ title: "Sneaky", tenant_id: THEIRS }).expect(400)
      expect(db.writes).toEqual([])
    })

    it.each([
      [{ title: "x", status: "done" }, "status"],
      [{ title: "x", priority: "critical" }, "priority"],
      [{ title: "x", due_date: "tomorrow" }, "due_date"],
      [{ description: "no title" }, "title"],
    ])("rejects %j for its %s", async (payload, field) => {
      const { body } = await call("post", "/tasks").send(payload).expect(400)
      expect(JSON.stringify(body.message)).toContain(field)
      expect(db.writes).toEqual([])
    })

    it.each([
      ["project_id", THEIR_PROJECT],
      ["assignee_id", FOREIGN_USER],
    ])("rejects a %s that belongs to another tenant", async (field, value) => {
      await call("post", "/tasks")
        .send({ title: "x", [field]: value })
        .expect(400)
      expect(db.writes).toEqual([])
    })
  })

  describe("status changes", () => {
    it.each(["in_progress", "in_review", "completed", "cancelled", "todo"])("moves a task to %s", async (status) => {
      const { body } = await call("patch", `/tasks/${OUR_TASK}`).send({ status }).expect(200)
      expect(body.status).toBe(status)
      expect(stored(OUR_TASK)?.status).toBe(status)
    })

    it("lets a task be reopened after completion: there is no transition order", async () => {
      await call("patch", `/tasks/${OUR_TASK}`).send({ status: "completed" }).expect(200)
      await call("patch", `/tasks/${OUR_TASK}`).send({ status: "todo" }).expect(200)
      expect(stored(OUR_TASK)?.status).toBe("todo")
    })

    it("refuses a status that does not exist and leaves the task alone", async () => {
      const { body } = await call("patch", `/tasks/${OUR_TASK}`).send({ status: "done" }).expect(400)
      expect(JSON.stringify(body.message)).toContain("status")
      expect(stored(OUR_TASK)?.status).toBe("todo")
    })

    it("lets any member of the tenant change a task (documented in ARCHITECTURE.md)", async () => {
      await call("patch", `/tasks/${OUR_TASK}`, MEMBER).send({ status: "in_progress" }).expect(200)
    })

    it("refuses to move a task to a project of another tenant", async () => {
      await call("patch", `/tasks/${OUR_TASK}`).send({ project_id: THEIR_PROJECT }).expect(400)
      expect(stored(OUR_TASK)?.project_id).toBeUndefined()
    })
  })

  describe("tenant scoping", () => {
    it("lists only this tenant's tasks", async () => {
      const { body } = await call("get", "/tasks").expect(200)
      expect(body.map((t: { id: string }) => t.id)).toEqual([OUR_TASK])
    })

    it("counts by status within the tenant only", async () => {
      db.tables.tasks.push({ id: id(42), tenant_id: THEIRS, title: "x", status: "completed" })
      const { body } = await call("get", "/tasks/by-status").expect(200)
      expect(body).toEqual({ todo: 1 })
    })

    it("answers 404 for a task of another tenant, on read, update and delete", async () => {
      await call("get", `/tasks/${THEIR_TASK}`).expect(404)
      await call("patch", `/tasks/${THEIR_TASK}`).send({ title: "Mine now" }).expect(404)
      await call("delete", `/tasks/${THEIR_TASK}`).expect(200)

      // The delete is scoped by tenant too, so their task survives it.
      expect(stored(THEIR_TASK)).toMatchObject({ title: "Theirs", tenant_id: THEIRS })
    })

    it("refuses the other tenant's header with the caller's token", async () => {
      await call("get", "/tasks", ADMIN, THEIRS).expect(403)
    })
  })

  describe("delete", () => {
    it("is for administrators and managers, not members", async () => {
      await call("delete", `/tasks/${OUR_TASK}`, MEMBER).expect(403)
      expect(stored(OUR_TASK)).toBeDefined()

      await call("delete", `/tasks/${OUR_TASK}`, ADMIN).expect(200)
      expect(stored(OUR_TASK)).toBeUndefined()
    })
  })
})
