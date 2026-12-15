import { INestApplication } from "@nestjs/common"
import { JwtService } from "@nestjs/jwt"
import request from "supertest"

import { id, startApp } from "../../test/app"
import { FakeSupabase, Row } from "../../test/fake-supabase"

const TENANT = id(1)
const ADMIN = id(10)
const MANAGER = id(11)
const MEMBER = id(12)
const COLLEAGUE = id(13)
const PROJECT = id(20)
const TASK = id(30)

const person = (userId: string, role: string): Row => ({
  id: userId,
  tenant_id: TENANT,
  role,
  full_name: `Person ${userId.slice(-2)}`,
  email: `${userId.slice(-2)}@example.com`,
  phone: "555-0100",
  department: "Design",
})

/** What PostgREST would embed; the fake does no joins, so the rows carry it. */
const embedded = () => ({ id: COLLEAGUE, full_name: "Person 13", email: "13@example.com" })

describe("who sees a colleague's contact details", () => {
  let app: INestApplication
  let db: FakeSupabase

  beforeEach(async () => {
    db = new FakeSupabase()
    db.tables = {
      tenants: [{ id: TENANT, status: "active" }],
      profiles: [
        person(ADMIN, "admin"),
        person(MANAGER, "manager"),
        person(MEMBER, "member"),
        person(COLLEAGUE, "member"),
      ],
      projects: [{ id: PROJECT, tenant_id: TENANT, team_members: [{ user: embedded() }] }],
      tasks: [{ id: TASK, tenant_id: TENANT, assignee: embedded() }],
    }
    app = await startApp(db)
  })

  afterEach(() => app?.close())

  const as = (userId: string, method: "get" | "patch", path: string) =>
    request(app.getHttpServer())
      [method](`/api/v1${path}`)
      .set("Authorization", `Bearer ${app.get(JwtService).sign({ sub: userId })}`)
      .set("x-tenant-id", TENANT)

  const find = (rows: Row[], userId: string) => rows.find((row) => row.id === userId)!

  it("hides email and phone of others from a member, keeping the name and role", async () => {
    const { body } = await as(MEMBER, "get", "/users").expect(200)

    expect(find(body, COLLEAGUE)).toMatchObject({ email: "", phone: null, full_name: "Person 13", role: "member" })
    expect(find(body, MEMBER)).toMatchObject({ email: "12@example.com", phone: "555-0100" })
  })

  it("hides them on a single user too", async () => {
    const { body } = await as(MEMBER, "get", `/users/${COLLEAGUE}`).expect(200)

    expect(body).toMatchObject({ email: "", phone: null })
  })

  it.each([
    ["administrator", ADMIN],
    ["manager", MANAGER],
  ])("shows them to a %s", async (_role, viewer) => {
    const { body } = await as(viewer, "get", "/users").expect(200)

    expect(find(body, COLLEAGUE)).toMatchObject({ email: "13@example.com", phone: "555-0100" })
  })

  it.each(["/projects", `/projects/${PROJECT}`, "/tasks", `/tasks/${TASK}`])(
    "hides the address embedded in %s from a member",
    async (path) => {
      const { body } = await as(MEMBER, "get", path).expect(200)

      expect(JSON.stringify(body)).toContain("Person 13")
      expect(JSON.stringify(body)).not.toContain("13@example.com")
    },
  )

  // The web draws this as an image, so any address in it is fetched by whoever looks.
  it("refuses a picture address", async () => {
    await as(MEMBER, "patch", `/users/${MEMBER}`).send({ avatar_url: "https://elsewhere.example/p.gif" }).expect(400)
  })

  describe("an administrator removing a user", () => {
    const remove = (target: string) =>
      request(app.getHttpServer())
        .delete(`/api/v1/users/${target}`)
        .set("Authorization", `Bearer ${app.get(JwtService).sign({ sub: ADMIN })}`)
        .set("x-tenant-id", TENANT)

    it("removes the sign-in and the profile together, or neither", async () => {
      db.authDeleteError = { code: "unexpected_failure", message: "Database error deleting user" }

      await remove(COLLEAGUE).expect(500)
      expect(find(db.tables.profiles, COLLEAGUE)).toBeDefined()

      await remove(COLLEAGUE).expect(200)
      expect(find(db.tables.profiles, COLLEAGUE)).toBeUndefined()
    })

    it("cannot remove a platform administrator, whom only the database can replace", async () => {
      find(db.tables.profiles, COLLEAGUE).is_platform_admin = true

      await remove(COLLEAGUE).expect(409)

      expect(db.authCalls).toEqual([])
    })

    it("cannot reach a user of another organisation", async () => {
      db.tables.profiles.push({ id: id(99), tenant_id: id(2), role: "member" })

      await remove(id(99)).expect(404)

      expect(db.authCalls).toEqual([])
    })
  })
})
