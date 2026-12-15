import type { ConfigService } from "@nestjs/config"
import { SupabaseService } from "./supabase.service"

const service = (env: Record<string, string>) => {
  const config = { get: (key: string) => env[key], getOrThrow: (key: string) => env[key] } as unknown as ConfigService
  const supabase = new SupabaseService(config)
  supabase.onModuleInit()
  return supabase
}

const BASE = { SUPABASE_URL: "http://localhost:54321", SUPABASE_SERVICE_ROLE_KEY: "service" }

describe("SupabaseService", () => {
  it("uses the service role for everything, and says so, when no JWT secret is configured", () => {
    const supabase = service(BASE)
    expect(supabase.enforcesRowLevelSecurity).toBe(false)
    expect(supabase.client).toBe(supabase.admin)
    expect(supabase.createScope("t", "u")).toBeNull()
  })

  it("refuses a JWT secret without the anon key PostgREST needs", () => {
    expect(() => service({ ...BASE, SUPABASE_JWT_SECRET: "s".repeat(32) })).toThrow(/SUPABASE_ANON_KEY/)
  })

  describe("with row level security enforced", () => {
    const configured = { ...BASE, SUPABASE_JWT_SECRET: "s".repeat(32), SUPABASE_ANON_KEY: "anon" }

    it("throws instead of using the service role outside a tenant request", () => {
      expect(() => service(configured).client).toThrow(/No tenant context/)
    })

    it("gives a tenant request its own client, distinct from the service role", () => {
      const supabase = service(configured)
      const scope = supabase.createScope("tenant-a", "user-1")!
      const seen = supabase.runInScope(scope, () => supabase.client)

      expect(seen).toBe(scope.client)
      expect(seen).not.toBe(supabase.admin)
    })

    it("keeps two concurrent requests apart", async () => {
      const supabase = service(configured)
      const a = supabase.createScope("tenant-a", "user-1")!
      const b = supabase.createScope("tenant-b", "user-2")!
      const read = (scope: typeof a, delay: number) =>
        supabase.runInScope(scope, async () => {
          await new Promise((resolve) => setTimeout(resolve, delay))
          return supabase.client
        })

      const [fromA, fromB] = await Promise.all([read(a, 20), read(b, 1)])
      expect(fromA).toBe(a.client)
      expect(fromB).toBe(b.client)
    })

    it("leaves the service role alone for the explicit admin paths", () => {
      const supabase = service(configured)
      expect(supabase.admin).toBe(supabase.admin)
    })
  })
})
