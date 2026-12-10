import { INestApplication, ValidationPipe } from "@nestjs/common"
import { JwtService } from "@nestjs/jwt"
import { Test } from "@nestjs/testing"
import request from "supertest"

import { FakeSupabase } from "../../test/fake-supabase"
import { AppModule } from "../app.module"
import { SupabaseService } from "../supabase/supabase.service"

const id = (n: number) => `00000000-0000-4000-a000-${String(n).padStart(12, "0")}`

const TENANT = id(1)
const ADMIN = id(10)
const MEMBER = id(12)

describe("the caller's own account", () => {
  let app: INestApplication
  let db: FakeSupabase

  beforeEach(async () => {
    process.env.SUPABASE_URL ??= "https://placeholder.supabase.co"
    process.env.SUPABASE_SERVICE_ROLE_KEY ??= "placeholder-service-role-key"
    process.env.JWT_SECRET ??= "test-secret"

    db = new FakeSupabase()
    db.tables = {
      tenants: [{ id: TENANT, status: "active" }],
      profiles: [
        { id: ADMIN, tenant_id: TENANT, role: "admin" },
        { id: MEMBER, tenant_id: TENANT, role: "member" },
      ],
    }
    // Only the sign-in address held by the auth service works, with one password.
    db.passwordAccepted = (email, password) =>
      password === "current-password" ? email.replace("@auth.example.com", "") : null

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

  afterEach(async () => {
    await app?.close()
    delete process.env.ANDROID_MIN_VERSION_CODE
  })

  const post = (userId: string, path: string, body: object) =>
    request(app.getHttpServer())
      .post(`/api/v1${path}`)
      .set("Authorization", `Bearer ${app.get(JwtService).sign({ sub: userId })}`)
      .send(body)

  const change = (userId: string, current: string, next: string) =>
    post(userId, "/auth/change-password", { current_password: current, new_password: next })

  describe("changing the password", () => {
    it("changes it when the current one is right", async () => {
      await change(MEMBER, "current-password", "a-new-password").expect(201)

      expect(db.authCalls).toEqual([{ op: "updatePassword", id: MEMBER, password: "a-new-password" }])
    })

    // 400, not 401: a client signs the user out on 401.
    it("answers 400 and changes nothing when the current one is wrong", async () => {
      await change(MEMBER, "wrong-password", "a-new-password").expect(400)

      expect(db.authCalls).toEqual([])
    })

    it("refuses a short new password", async () => {
      await change(MEMBER, "current-password", "short").expect(400)
    })

    it("limits guesses per account", async () => {
      for (let n = 0; n < 10; n++) await change(MEMBER, "wrong-password", "a-new-password").expect(400)

      await change(MEMBER, "current-password", "a-new-password").expect(429)
      await change(ADMIN, "current-password", "a-new-password").expect(201)
    })

    it("needs a signed-in caller", async () => {
      await request(app.getHttpServer()).post("/api/v1/auth/change-password").send({}).expect(401)
    })
  })

  describe("deleting the account", () => {
    const remove = (userId: string, password: string) => post(userId, "/auth/delete-account", { password })

    it("deletes the caller once the password is confirmed", async () => {
      await remove(MEMBER, "current-password").expect(201)

      expect(db.authCalls).toEqual([{ op: "deleteUser", id: MEMBER }])
      expect(db.tables.profiles.map((profile) => profile.id)).toEqual([ADMIN])
    })

    it("keeps the account when the password is wrong", async () => {
      await remove(MEMBER, "wrong-password").expect(400)

      expect(db.authCalls).toEqual([])
    })

    it("keeps the whole account when removing it fails, so it can be tried again", async () => {
      db.authDeleteError = { code: "unexpected_failure", message: "Database error deleting user" }

      await remove(MEMBER, "current-password").expect(500)
      expect(db.tables.profiles.map((profile) => profile.id)).toEqual([ADMIN, MEMBER])

      await remove(MEMBER, "current-password").expect(201)
    })

    it("keeps a platform administrator", async () => {
      db.tables.profiles[1].is_platform_admin = true

      await remove(MEMBER, "current-password").expect(409)
    })

    it("keeps the last administrator of an organisation", async () => {
      await remove(ADMIN, "current-password").expect(409)

      expect(db.authCalls).toEqual([])
    })

    it("lets an administrator leave when another one stays", async () => {
      db.tables.profiles.push({ id: id(13), tenant_id: TENANT, role: "admin" })

      await remove(ADMIN, "current-password").expect(201)
    })
  })

  describe("GET /app-config", () => {
    const config = () => request(app.getHttpServer()).get("/api/v1/app-config").expect(200)

    it("is public and allows every version by default", async () => {
      expect((await config()).body).toEqual({ android: { minSupportedVersionCode: 1 } })
    })

    it("takes the minimum from the environment, ignoring nonsense", async () => {
      process.env.ANDROID_MIN_VERSION_CODE = "7"
      expect((await config()).body.android.minSupportedVersionCode).toBe(7)

      process.env.ANDROID_MIN_VERSION_CODE = "seven"
      expect((await config()).body.android.minSupportedVersionCode).toBe(1)
    })
  })
})
