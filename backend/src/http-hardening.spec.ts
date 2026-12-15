import { INestApplication } from "@nestjs/common"
import { JwtService } from "@nestjs/jwt"
import { Test } from "@nestjs/testing"
import request from "supertest"

import { FakeSupabase } from "../test/fake-supabase"
import { AppModule } from "./app.module"
import { configureApp } from "./common/configure-app"
import { SupabaseService } from "./supabase/supabase.service"

const TENANT = "00000000-0000-4000-a000-000000000001"
const ADMIN = "00000000-0000-4000-a000-000000000010"

async function boot(env: Record<string, string | undefined>): Promise<{ app: INestApplication; db: FakeSupabase }> {
  process.env.SUPABASE_URL ??= "https://placeholder.supabase.co"
  process.env.SUPABASE_SERVICE_ROLE_KEY ??= "placeholder-service-role-key"
  process.env.JWT_SECRET ??= "test-secret"
  for (const [key, value] of Object.entries(env)) {
    if (value === undefined) delete process.env[key]
    else process.env[key] = value
  }

  const db = new FakeSupabase()
  db.tables = {
    tenants: [{ id: TENANT, status: "active" }],
    profiles: [{ id: ADMIN, tenant_id: TENANT, role: "admin", email: "a@example.com", is_platform_admin: false }],
    projects: [],
  }
  const moduleRef = await Test.createTestingModule({ imports: [AppModule] })
    .overrideProvider(SupabaseService)
    .useValue(db)
    .compile()
  const app = moduleRef.createNestApplication()
  configureApp(app)
  await app.listen(0, "127.0.0.1")
  return { app, db }
}

describe("HTTP hardening", () => {
  const touched = ["NODE_ENV", "ENABLE_SWAGGER", "THROTTLE_LIMIT"]
  const saved: Record<string, string | undefined> = {}
  beforeAll(() => touched.forEach((key) => (saved[key] = process.env[key])))
  afterEach(() =>
    touched.forEach((key) => (saved[key] === undefined ? delete process.env[key] : (process.env[key] = saved[key]))),
  )

  describe("security headers", () => {
    it("sets helmet headers and hides the framework", async () => {
      const { app } = await boot({})
      const res = await request(app.getHttpServer()).get("/api/v1/health").expect(200)
      expect(res.headers["x-content-type-options"]).toBe("nosniff")
      expect(res.headers["strict-transport-security"]).toBeDefined()
      expect(res.headers["x-powered-by"]).toBeUndefined()
      await app.close()
    })
  })

  describe("swagger", () => {
    it("is served outside production", async () => {
      const { app } = await boot({ NODE_ENV: "development", ENABLE_SWAGGER: undefined })
      await request(app.getHttpServer()).get("/api/docs").expect(200)
      await app.close()
    })

    it("is not served in production", async () => {
      const { app } = await boot({ NODE_ENV: "production", ENABLE_SWAGGER: undefined })
      await request(app.getHttpServer()).get("/api/docs").expect(404)
      await request(app.getHttpServer()).get("/api/docs-json").expect(404)
      await app.close()
    })

    it("is served in production only when ENABLE_SWAGGER=true", async () => {
      const { app } = await boot({ NODE_ENV: "production", ENABLE_SWAGGER: "true" })
      await request(app.getHttpServer()).get("/api/docs").expect(200)
      await app.close()
    })
  })

  describe("id parameters", () => {
    it("rejects an id that is not a UUID before it reaches a query", async () => {
      const { app, db } = await boot({ NODE_ENV: "test" })
      const token = app.get(JwtService).sign({ sub: ADMIN })
      const res = await request(app.getHttpServer())
        .get("/api/v1/projects/not-a-uuid")
        .set("Authorization", `Bearer ${token}`)
        .set("x-tenant-id", TENANT)
        .expect(400)
      expect(JSON.stringify(res.body.message)).toMatch(/uuid/i)
      expect(db.filters.some((f) => f.table === "projects")).toBe(false)
      await app.close()
    })
  })

  describe("throttling", () => {
    it("answers 429 once a client exceeds the global limit", async () => {
      const { app } = await boot({ THROTTLE_LIMIT: "3" })
      const server = request(app.getHttpServer())
      for (let n = 0; n < 3; n++) await server.get("/api/v1/app-config").expect(200)
      await server.get("/api/v1/app-config").expect(429)
      await app.close()
    })

    it("keeps the health check out of the limit so monitors are never throttled", async () => {
      const { app } = await boot({ THROTTLE_LIMIT: "2" })
      const server = request(app.getHttpServer())
      for (let n = 0; n < 6; n++) await server.get("/api/v1/health").expect(200)
      await app.close()
    })

    it("applies a stricter limit to sign-in than to the rest of the API", async () => {
      const { app } = await boot({ THROTTLE_LIMIT: "1000" })
      const server = request(app.getHttpServer())
      const statuses: number[] = []
      for (let n = 0; n < 25; n++) {
        statuses.push(
          (await server.post("/api/v1/auth/login").send({ email: `u${n}@example.com`, password: "x" })).status,
        )
      }
      expect(statuses).toContain(429)
      // not the per-account guard: every attempt used a different email
      expect(statuses.indexOf(429)).toBeLessThanOrEqual(20)
      await app.close()
    })
  })
})
