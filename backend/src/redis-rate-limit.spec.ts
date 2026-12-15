import { INestApplication } from "@nestjs/common"
import { Test } from "@nestjs/testing"
import Redis from "ioredis"
import request from "supertest"

import { FakeSupabase } from "../test/fake-supabase"
import { AppModule } from "./app.module"
import { configureApp } from "./common/configure-app"
import { SupabaseService } from "./supabase/supabase.service"

// Needs a Redis: REDIS_URL=redis://127.0.0.1:6379/15 pnpm exec jest redis-rate-limit
// Skipped otherwise; CI provides one.
const REDIS_URL = process.env.TEST_REDIS_URL
const maybe = REDIS_URL ? describe : describe.skip

async function instance(redisUrl: string | undefined): Promise<INestApplication> {
  process.env.SUPABASE_URL ??= "https://placeholder.supabase.co"
  process.env.SUPABASE_SERVICE_ROLE_KEY ??= "placeholder-service-role-key"
  process.env.JWT_SECRET ??= "test-secret"
  if (redisUrl) process.env.REDIS_URL = redisUrl
  else delete process.env.REDIS_URL

  const moduleRef = await Test.createTestingModule({ imports: [AppModule] })
    .overrideProvider(SupabaseService)
    .useValue(new FakeSupabase())
    .compile()
  const app = moduleRef.createNestApplication()
  configureApp(app)
  await app.listen(0, "127.0.0.1")
  return app
}

const login = (app: INestApplication, email: string) =>
  request(app.getHttpServer()).post("/api/v1/auth/login").send({ email, password: "wrong-password" })

describe("rate limits without Redis", () => {
  it("are per instance: a second app has its own count (the documented limitation)", async () => {
    delete process.env.THROTTLE_LIMIT
    const a = await instance(undefined)
    const b = await instance(undefined)
    for (let n = 0; n < 10; n++) await login(a, "victim@example.com")
    expect((await login(a, "victim@example.com")).status).toBe(429)
    expect((await login(b, "victim@example.com")).status).toBe(401)
    await a.close()
    await b.close()
  })
})

describe("rate limits when Redis is down", () => {
  it("keep sign-in working and still enforce a per-instance limit", async () => {
    delete process.env.THROTTLE_LIMIT
    const app = await instance("redis://127.0.0.1:1/0")
    for (let n = 0; n < 10; n++) expect((await login(app, "victim@example.com")).status).toBe(401)
    expect((await login(app, "victim@example.com")).status).toBe(429)
    await app.close()
    delete process.env.REDIS_URL
  }, 30_000)
})

maybe("rate limits shared through Redis", () => {
  let redis: Redis
  beforeAll(() => {
    redis = new Redis(REDIS_URL!)
  })
  beforeEach(async () => {
    await redis.flushdb()
  })
  afterAll(async () => {
    await redis.quit()
    delete process.env.THROTTLE_LIMIT
    delete process.env.REDIS_URL
  })

  it("count sign-in attempts across two instances", async () => {
    delete process.env.THROTTLE_LIMIT
    const a = await instance(REDIS_URL)
    const b = await instance(REDIS_URL)
    for (let n = 0; n < 5; n++) await login(a, "victim@example.com")
    for (let n = 0; n < 5; n++) await login(b, "victim@example.com")

    // The eleventh attempt is refused by whichever instance sees it, because the count lives in Redis.
    expect((await login(a, "victim@example.com")).status).toBe(429)
    expect((await login(b, "victim@example.com")).status).toBe(429)
    // A different account is untouched.
    expect((await login(b, "other@example.com")).status).toBe(401)
    await a.close()
    await b.close()
  })

  it("share the global request limit across two instances", async () => {
    process.env.THROTTLE_LIMIT = "4"
    const a = await instance(REDIS_URL)
    const b = await instance(REDIS_URL)
    const get = (app: INestApplication) => request(app.getHttpServer()).get("/api/v1/app-config")
    await get(a).expect(200)
    await get(a).expect(200)
    await get(b).expect(200)
    await get(b).expect(200)
    await get(a).expect(429)
    await get(b).expect(429)
    await a.close()
    await b.close()
  })

  it("let the window expire", async () => {
    process.env.THROTTLE_LIMIT = "1"
    const a = await instance(REDIS_URL)
    await request(a.getHttpServer()).get("/api/v1/app-config").expect(200)
    await request(a.getHttpServer()).get("/api/v1/app-config").expect(429)
    const keys = await redis.keys("*")
    expect(keys.length).toBeGreaterThan(0)
    for (const key of keys) expect(await redis.pttl(key)).toBeGreaterThan(0) // every key expires
    await a.close()
  })
})
