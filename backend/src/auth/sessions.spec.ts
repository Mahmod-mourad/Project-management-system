import { INestApplication } from "@nestjs/common"
import { JwtService } from "@nestjs/jwt"
import request from "supertest"

import { id, startApp } from "../../test/app"
import { FakeSupabase } from "../../test/fake-supabase"
import { AuthService } from "./auth.service"

const TENANT = id(1)
const MEMBER = id(12)
const OTHER = id(13)

describe("ending sessions", () => {
  let app: INestApplication
  let db: FakeSupabase

  beforeEach(async () => {
    db = new FakeSupabase()
    db.tables = {
      tenants: [{ id: TENANT, status: "active" }],
      profiles: [
        { id: MEMBER, tenant_id: TENANT, role: "member" },
        { id: OTHER, tenant_id: TENANT, role: "member" },
      ],
    }
    db.passwordAccepted = (_email, password) => (password === "current-password" ? MEMBER : null)
    app = await startApp(db)
  })

  afterEach(() => app?.close())

  // What every token looked like before sessions could be ended.
  const oldToken = (userId: string) => app.get(JwtService).sign({ sub: userId })
  const server = () => request(app.getHttpServer())
  const whoAmI = (token: string) => server().get("/api/v1/auth/profile").set("Authorization", `Bearer ${token}`)
  const post = (token: string, path: string, body: object = {}) =>
    server().post(`/api/v1${path}`).set("Authorization", `Bearer ${token}`).send(body)
  const signIn = async () => {
    const body = { email: "member@example.com", password: "current-password" }
    return (await server().post("/api/v1/auth/login").send(body).expect(201)).body.access_token as string
  }

  it("still accepts a token issued before this existed", async () => {
    await whoAmI(oldToken(MEMBER)).expect(200)
  })

  it("refuses every earlier token of the caller after signing out", async () => {
    const phone = await signIn()
    const laptop = oldToken(MEMBER)

    await post(phone, "/auth/logout").expect(201)

    await whoAmI(phone).expect(401)
    await whoAmI(laptop).expect(401)
    await post(phone, "/auth/refresh").expect(401)
    await whoAmI(oldToken(OTHER)).expect(200)
  })

  it("accepts a new sign-in, and its refreshed token, after signing out", async () => {
    await post(await signIn(), "/auth/logout").expect(201)

    const fresh = await signIn()
    const refreshed = (await post(fresh, "/auth/refresh").expect(201)).body.access_token

    await whoAmI(fresh).expect(200)
    await whoAmI(refreshed).expect(200)
  })

  it("ends the other sessions on a password change and hands the caller a new one", async () => {
    const stolen = oldToken(MEMBER)

    const { body } = await post(await signIn(), "/auth/change-password", {
      current_password: "current-password",
      new_password: "a-new-password",
    }).expect(201)

    await whoAmI(stolen).expect(401)
    await whoAmI(body.access_token).expect(200)
  })

  it("ends nothing when the current password is wrong", async () => {
    const token = oldToken(MEMBER)

    await post(token, "/auth/change-password", { current_password: "nope", new_password: "a-new-password" }).expect(400)

    await whoAmI(token).expect(200)
  })

  // A sign-out can land between the guard's check and the signing.
  it("does not carry a session past a sign-out that happens during a refresh", async () => {
    const checked = { ...db.tables.profiles[0] } as { id: string; tenant_id: string }
    db.tables.profiles[0].token_version = 1

    const { access_token } = await app.get(AuthService).refreshToken(checked)

    await whoAmI(access_token).expect(401)
  })

  // A 401 would sign the user out because the database blinked.
  it("answers 500, not 401, when the session cannot be checked", async () => {
    db.failNextRead("profiles", { code: "08006", message: "connection failure" })

    await whoAmI(oldToken(MEMBER)).expect(500)
  })
})
