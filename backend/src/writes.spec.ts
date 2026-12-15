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
const PROJECT = id(30)
const TASK = id(40)
const FOREIGN_TASK = id(41)
const NEW = id(50)
const OUTAGE = { code: "57014", message: "statement timeout" }

describe("writes that a phone can safely repeat", () => {
  let app: INestApplication
  let db: FakeSupabase

  function seed() {
    db.tables = {
      tenants: [{ id: OURS, status: "active" }],
      profiles: [
        { id: ME, tenant_id: OURS, role: "manager", email: "me@example.com", is_platform_admin: false },
        { id: COLLEAGUE, tenant_id: OURS, role: "member" },
      ],
      projects: [{ id: PROJECT, tenant_id: OURS, name: "Website" }],
      project_members: [{ id: id(60), project_id: PROJECT, user_id: ME }],
      tasks: [
        { id: TASK, tenant_id: OURS, title: "Mine" },
        { id: FOREIGN_TASK, tenant_id: THEIRS, title: "Theirs" },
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

  const call = (method: "get" | "post" | "patch", path: string) =>
    request(app.getHttpServer())
      [method](`/api/v1${path}`)
      .set("Authorization", `Bearer ${app.get(JwtService).sign({ sub: ME })}`)
      .set("x-tenant-id", OURS)

  const named = (table: string, rowId: string) => db.tables[table].filter((row) => row.id === rowId)
  const team = () => db.tables.project_members.map((row) => row.user_id).sort()

  it.each([
    ["tasks", { title: "Call the client" }, { title: "Call the client today" }],
    ["projects", { name: "Launch" }, { name: "Launch v2" }],
  ])("sending the same new %s twice leaves one, with the latest values", async (table, first, second) => {
    await call("post", `/${table}`)
      .send({ id: NEW, ...first })
      .expect(201)
    const { body } = await call("post", `/${table}`)
      .send({ id: NEW, ...second })
      .expect(201)

    expect(named(table, NEW)).toHaveLength(1)
    expect(body).toMatchObject({ id: NEW, ...second })
  })

  it("will not take over another tenant's row by naming its id", async () => {
    await call("post", "/tasks").send({ id: FOREIGN_TASK, title: "Hijack" }).expect(409)

    expect(named("tasks", FOREIGN_TASK)[0]).toMatchObject({ title: "Theirs", tenant_id: THEIRS })
  })

  it("does not let an update change a row's id", async () => {
    await call("patch", `/tasks/${TASK}`).send({ id: NEW }).expect(400)
  })

  it("answers an update with nothing in it with the row as it is", async () => {
    const { body } = await call("patch", `/tasks/${TASK}`).send({}).expect(200)

    expect(body).toMatchObject({ title: "Mine" })
  })

  it("keeps the old team when adding the new one fails", async () => {
    db.failNextWrite("project_members", OUTAGE, "insert")

    await call("patch", `/projects/${PROJECT}`)
      .send({ team_member_ids: [COLLEAGUE] })
      .expect(500)

    expect(team()).toEqual([ME])
  })

  it("sets the team to exactly the people named", async () => {
    await call("patch", `/projects/${PROJECT}`)
      .send({ team_member_ids: [COLLEAGUE] })
      .expect(200)
    expect(team()).toEqual([COLLEAGUE])

    await call("patch", `/projects/${PROJECT}`).send({ team_member_ids: [] }).expect(200)
    expect(team()).toEqual([])
  })

  it.each([
    ["tasks", `/tasks/${TASK}`],
    ["tasks", `/projects/${PROJECT}/stats`],
    ["tenants", "/tasks"],
  ])("reports a failure reading %s as a failure (%s)", async (table, path) => {
    db.failNextRead(table, OUTAGE)

    await call("get", path).expect(500)
  })
})
