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
const ADMIN = id(10)
const MANAGER = id(11)
const MEMBER = id(12)
const OUTSIDER = id(20)
const OUR_PROJECT = id(30)
const THEIR_PROJECT = id(31)
const OUR_TASK = id(40)

describe("access control over HTTP", () => {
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

  function seed() {
    db.writes = []
    db.filters = []
    db.tables = {
      tenants: [
        { id: OURS, status: "active" },
        { id: THEIRS, status: "active" },
      ],
      profiles: [
        profile(ADMIN, OURS, "admin"),
        profile(MANAGER, OURS, "manager"),
        profile(MEMBER, OURS, "member"),
        profile(OUTSIDER, THEIRS, "admin"),
      ],
      projects: [
        { id: OUR_PROJECT, tenant_id: OURS, name: "Ours" },
        { id: THEIR_PROJECT, tenant_id: THEIRS, name: "Theirs" },
      ],
      tasks: [{ id: OUR_TASK, tenant_id: OURS, title: "Ours" }],
      project_members: [],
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

  function as(userId: string) {
    const token = app.get(JwtService).sign({ sub: userId })
    const server = request(app.getHttpServer())
    const send = (method: "get" | "post" | "patch" | "delete", path: string) =>
      server[method](`/api/v1${path}`).set("Authorization", `Bearer ${token}`).set("x-tenant-id", OURS)

    return {
      get: (path: string) => send("get", path),
      post: (path: string, body: object) => send("post", path).send(body),
      patch: (path: string, body: object) => send("patch", path).send(body),
      delete: (path: string) => send("delete", path),
    }
  }

  describe("ids from another tenant", () => {
    it.each([
      ["project_id", THEIR_PROJECT],
      ["assignee_id", OUTSIDER],
    ])("refuses a new task whose %s belongs elsewhere", async (field, value) => {
      await as(ADMIN)
        .post("/tasks", { title: "Probe", [field]: value })
        .expect(400)

      expect(db.writes).toEqual([])
    })

    it.each([
      ["project_id", THEIR_PROJECT],
      ["assignee_id", OUTSIDER],
    ])("refuses moving a task to a foreign %s", async (field, value) => {
      await as(ADMIN)
        .patch(`/tasks/${OUR_TASK}`, { [field]: value })
        .expect(400)

      expect(db.writes).toEqual([])
    })

    it("refuses a foreign manager on a new project and on an update", async () => {
      await as(ADMIN).post("/projects", { name: "Probe", manager_id: OUTSIDER }).expect(400)
      await as(ADMIN).patch(`/projects/${OUR_PROJECT}`, { manager_id: OUTSIDER }).expect(400)

      expect(db.writes).toEqual([])
    })

    it("accepts ids from the caller's own tenant, and null to clear one", async () => {
      await as(ADMIN).post("/tasks", { title: "Fine", project_id: OUR_PROJECT, assignee_id: MEMBER }).expect(201)
      await as(ADMIN).patch(`/tasks/${OUR_TASK}`, { assignee_id: null }).expect(200)
      await as(ADMIN).post("/projects", { name: "Fine", manager_id: MANAGER }).expect(201)
    })

    it("only embeds this tenant's tasks in a project", async () => {
      await as(ADMIN).get(`/projects/${OUR_PROJECT}`).expect(200)

      expect(db.filters).toContainEqual({ table: "projects", column: "tasks.tenant_id", value: OURS })
    })

    it("answers 404 for the stats of a foreign project", async () => {
      await as(ADMIN).get(`/projects/${THEIR_PROJECT}/stats`).expect(404)
    })
  })

  describe("roles", () => {
    it("stops a member creating, editing or deleting a project", async () => {
      await as(MEMBER).post("/projects", { name: "Nope" }).expect(403)
      await as(MEMBER).patch(`/projects/${OUR_PROJECT}`, { name: "Nope" }).expect(403)
      await as(MEMBER).delete(`/projects/${OUR_PROJECT}`).expect(403)

      expect(db.writes).toEqual([])
    })

    it.each([
      ["admin", ADMIN],
      ["manager", MANAGER],
    ])("lets the %s manage projects and delete tasks", async (_role, userId) => {
      await as(userId).post("/projects", { name: "Yes" }).expect(201)
      await as(userId).patch(`/projects/${OUR_PROJECT}`, { name: "Yes" }).expect(200)
      await as(userId).delete(`/tasks/${OUR_TASK}`).expect(200)
      await as(userId).delete(`/projects/${OUR_PROJECT}`).expect(200)
    })

    it("lets a member read, create and edit tasks, but not delete them", async () => {
      await as(MEMBER).get("/projects").expect(200)
      await as(MEMBER).post("/tasks", { title: "Mine" }).expect(201)
      await as(MEMBER).patch(`/tasks/${OUR_TASK}`, { status: "completed" }).expect(200)
      await as(MEMBER).delete(`/tasks/${OUR_TASK}`).expect(403)
    })
  })

  describe("database errors", () => {
    it.each([
      ["23505", 409],
      ["23503", 400],
      ["23514", 400],
      ["23502", 400],
      ["22P02", 400],
      ["XX000", 500],
    ])("turns %s into %i without repeating the database message", async (code, status) => {
      db.failNextWrite("tasks", { code, message: "secret_internal_detail" })

      const response = await as(ADMIN).post("/tasks", { title: "x" }).expect(status)

      expect(JSON.stringify(response.body)).not.toContain("secret_internal_detail")
    })

    it("says which dates are wrong", async () => {
      db.failNextWrite("projects", { code: "23514", message: 'violates "projects_dates_ordered"' })

      const response = await as(ADMIN).post("/projects", { name: "x" }).expect(400)

      expect(response.body.message).toBe("end_date cannot be before start_date")
    })

    it("answers 404 when updating something that is not there", async () => {
      await as(ADMIN)
        .patch(`/tasks/${id(999)}`, { title: "x" })
        .expect(404)
      await as(ADMIN)
        .patch(`/projects/${id(999)}`, { name: "x" })
        .expect(404)
    })

    it("changes only the team when that is all the request holds", async () => {
      await as(ADMIN)
        .patch(`/projects/${OUR_PROJECT}`, { team_member_ids: [MEMBER] })
        .expect(200)

      expect(db.tables.project_members).toEqual([expect.objectContaining({ user_id: MEMBER })])
    })

    it("answers 404 for the team of a foreign project, and writes nothing", async () => {
      await as(ADMIN)
        .patch(`/projects/${THEIR_PROJECT}`, { team_member_ids: [MEMBER] })
        .expect(404)

      expect(db.writes).toEqual([])
    })

    it("leaves the team alone when team_member_ids is null", async () => {
      await as(ADMIN).patch(`/projects/${OUR_PROJECT}`, { name: "x", team_member_ids: null }).expect(200)

      expect(db.writes.map((w) => w.table)).toEqual(["projects"])
    })
  })

  describe("sign in", () => {
    const signIn = (email: string) =>
      request(app.getHttpServer()).post("/api/v1/auth/login").send({ email, password: "password123" })

    it("refuses a suspended tenant with a reason", async () => {
      db.passwordAccepted = () => MEMBER
      db.tables.tenants[0].status = "suspended"

      const response = await signIn("suspended@example.com").expect(403)

      expect(response.body.message).toMatch(/suspended/i)
    })

    it("still lets a platform administrator in, who may need to reactivate it", async () => {
      db.passwordAccepted = () => ADMIN
      db.tables.tenants[0].status = "suspended"
      db.tables.profiles[0].is_platform_admin = true

      await signIn("operator@example.com").expect(201)
    })

    it("blocks an address after ten attempts, without blocking other accounts", async () => {
      db.passwordAccepted = () => null

      for (let attempt = 0; attempt < 10; attempt++) await signIn("target@example.com").expect(401)

      await signIn("target@example.com").expect(429)
      await signIn("TARGET@example.com ").expect(429)
      await signIn("someone-else@example.com").expect(401)
    })
  })
})
