import { INestApplication } from "@nestjs/common"
import { JwtService } from "@nestjs/jwt"
import request from "supertest"

import { id, startApp } from "../../test/app"
import { FakeSupabase } from "../../test/fake-supabase"
import { NotificationGateway } from "./notification.gateway"
import { NotificationService } from "./notification.service"

const OURS = id(1)
const THEIRS = id(2)
const ME = id(10)
const COLLEAGUE = id(11)
const STRANGER = id(20)
const MINE = id(50)
const COLLEAGUES = id(51)
const THEIRS_N = id(52)

describe("notifications over HTTP", () => {
  let app: INestApplication
  let db: FakeSupabase
  const emitted: { room: string; event: string; data: unknown }[] = []

  const note = (n: string, user: string, tenant: string, read = false) => ({
    id: n,
    tenant_id: tenant,
    user_id: user,
    title: "t",
    message: "m",
    read,
  })

  beforeAll(async () => {
    db = new FakeSupabase()
    app = await startApp(db)
    // No socket server in tests: record what would have been emitted.
    const gateway = app.get(NotificationGateway)
    gateway.server = {
      to: (room: string) => ({ emit: (event: string, data: unknown) => emitted.push({ room, event, data }) }),
    } as never
  })
  afterAll(async () => app?.close())

  beforeEach(() => {
    emitted.length = 0
    db.writes = []
    const profile = (userId: string, tenant: string) => ({
      id: userId,
      tenant_id: tenant,
      role: "member",
      email: `${userId}@example.com`,
      is_platform_admin: false,
    })
    db.tables = {
      tenants: [
        { id: OURS, status: "active" },
        { id: THEIRS, status: "active" },
      ],
      profiles: [profile(ME, OURS), profile(COLLEAGUE, OURS), profile(STRANGER, THEIRS)],
      notifications: [note(MINE, ME, OURS), note(COLLEAGUES, COLLEAGUE, OURS), note(THEIRS_N, STRANGER, THEIRS)],
    }
  })

  const call = (method: "get" | "post" | "patch", path: string, as = ME, tenant = OURS) =>
    request(app.getHttpServer())
      [method](`/api/v1${path}`)
      .set("Authorization", `Bearer ${app.get(JwtService).sign({ sub: as })}`)
      .set("x-tenant-id", tenant)

  const stored = (nid: string) => db.tables.notifications.find((row) => row.id === nid)

  it("requires a signed-in caller", async () => {
    await request(app.getHttpServer()).get("/api/v1/notifications").set("x-tenant-id", OURS).expect(401)
  })

  it("lists only the caller's own notifications, not a colleague's or another tenant's", async () => {
    const { body } = await call("get", "/notifications").expect(200)
    expect(body.map((n: { id: string }) => n.id)).toEqual([MINE])
  })

  it("refuses another tenant's header", async () => {
    await call("get", "/notifications", ME, THEIRS).expect(403)
  })

  it("marks one of the caller's notifications read", async () => {
    await call("patch", `/notifications/${MINE}/read`).expect(200)
    expect(stored(MINE)?.read).toBe(true)
  })

  it.each([
    ["a colleague's", COLLEAGUES],
    ["another tenant's", THEIRS_N],
  ])("answers 404 and changes nothing when marking %s notification", async (_label, target) => {
    await call("patch", `/notifications/${target}/read`).expect(404)
    expect(stored(target)?.read).toBe(false)
  })

  it("marks all of the caller's own as read and leaves everybody else's", async () => {
    db.tables.notifications.push(note(id(53), ME, OURS))
    await call("post", "/notifications/mark-all-read").expect(201)
    expect(db.tables.notifications.filter((n) => n.user_id === ME).every((n) => n.read)).toBe(true)
    expect(stored(COLLEAGUES)?.read).toBe(false)
    expect(stored(THEIRS_N)?.read).toBe(false)
  })

  describe("NotificationService.create", () => {
    it("stores the notification unread and pushes it to the recipient's room only", async () => {
      const created = await app.get(NotificationService).notifySystemAlert(OURS, ME, "Heads up")

      expect(created).toMatchObject({ tenant_id: OURS, user_id: ME, read: false, message: "Heads up" })
      expect(emitted).toEqual([{ room: `user:${ME}`, event: "notification", data: created }])
    })

    it("does not push when the insert fails", async () => {
      db.failNextWrite("notifications", { code: "XX000", message: "down" }, "insert")
      await expect(app.get(NotificationService).notifySystemAlert(OURS, ME, "x")).rejects.toMatchObject({
        code: "XX000",
      })
      expect(emitted).toEqual([])
    })
  })
})
