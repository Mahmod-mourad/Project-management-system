/**
 * Runs the real API (real SupabaseService, real PostgREST, real PostgreSQL with
 * scripts/*.sql applied) and proves a tenant cannot reach another tenant's rows,
 * even through a query that forgets .eq("tenant_id").
 *
 * Needs the stack, so it only runs when RLS_TEST_DATABASE_URL is set:
 *   RLS_TEST_DATABASE_URL  psql connection string of the database behind PostgREST
 *   SUPABASE_URL           PostgREST (or the Supabase gateway) base URL
 *   SUPABASE_SERVICE_ROLE_KEY, SUPABASE_ANON_KEY, SUPABASE_JWT_SECRET
 * CI starts Postgres 16 and PostgREST for it; locally `supabase start` works.
 */
import { INestApplication } from "@nestjs/common"
import { JwtService } from "@nestjs/jwt"
import { Test } from "@nestjs/testing"
import { execFileSync } from "node:child_process"
import request from "supertest"

import { AppModule } from "../src/app.module"
import { configureApp } from "../src/common/configure-app"
import { SupabaseService } from "../src/supabase/supabase.service"

const DATABASE_URL = process.env.RLS_TEST_DATABASE_URL
const maybe = DATABASE_URL ? describe : describe.skip

const A = "cccccccc-0000-4000-a000-00000000000a"
const B = "cccccccc-0000-4000-a000-00000000000b"
const USER_A = "cccccccc-0000-4000-a000-0000000000a1"
const USER_B = "cccccccc-0000-4000-a000-0000000000b1"
const PROJECT_A = "cccccccc-0000-4000-a000-0000000000a2"
const PROJECT_B = "cccccccc-0000-4000-a000-0000000000b2"
const TASK_A = "cccccccc-0000-4000-a000-0000000000a3"
const TASK_B = "cccccccc-0000-4000-a000-0000000000b3"

function sql(statement: string): string {
  return execFileSync("psql", [DATABASE_URL!, "-v", "ON_ERROR_STOP=1", "-At", "-q", "-c", statement], {
    encoding: "utf8",
  }).trim()
}

maybe("API against a real database with row level security", () => {
  let app: INestApplication
  let supabase: SupabaseService

  const as = (userId: string, tenant: string) => {
    const token = app.get(JwtService).sign({ sub: userId, tenant_id: tenant })
    const call = (method: "get" | "post" | "patch" | "delete", path: string) =>
      request(app.getHttpServer())
        [method](`/api/v1${path}`)
        .set("Authorization", `Bearer ${token}`)
        .set("x-tenant-id", tenant)
    return call
  }

  beforeAll(async () => {
    sql(`
      DELETE FROM tenants WHERE id IN ('${A}', '${B}');
      DELETE FROM auth.users WHERE id IN ('${USER_A}', '${USER_B}');
      INSERT INTO auth.users (id, email) VALUES ('${USER_A}', 'a@rls.test'), ('${USER_B}', 'b@rls.test');
      INSERT INTO tenants (id, name) VALUES ('${A}', 'RLS A'), ('${B}', 'RLS B');
      INSERT INTO profiles (id, tenant_id, email, full_name, role) VALUES
        ('${USER_A}', '${A}', 'a@rls.test', 'A', 'admin'), ('${USER_B}', '${B}', 'b@rls.test', 'B', 'admin');
      INSERT INTO projects (id, tenant_id, name) VALUES ('${PROJECT_A}', '${A}', 'Project A'), ('${PROJECT_B}', '${B}', 'Project B');
      INSERT INTO tasks (id, tenant_id, project_id, title) VALUES
        ('${TASK_A}', '${A}', '${PROJECT_A}', 'Task A'), ('${TASK_B}', '${B}', '${PROJECT_B}', 'Task B');
    `)

    const moduleRef = await Test.createTestingModule({ imports: [AppModule] }).compile()
    app = moduleRef.createNestApplication()
    configureApp(app)
    await app.listen(0, "127.0.0.1")
    supabase = app.get(SupabaseService)
  })

  afterAll(async () => {
    await app?.close()
    sql(
      `DELETE FROM tenants WHERE id IN ('${A}', '${B}'); DELETE FROM auth.users WHERE id IN ('${USER_A}', '${USER_B}');`,
    )
  })

  it("is enforcing row level security (SUPABASE_JWT_SECRET is set)", () => {
    expect(supabase.enforcesRowLevelSecurity).toBe(true)
  })

  describe("through the HTTP API", () => {
    it("lists only the caller's tasks", async () => {
      const { body } = await as(USER_A, A)("get", "/tasks").expect(200)
      expect(body.map((t: { id: string }) => t.id)).toEqual([TASK_A])
    })

    it("answers 404 for another tenant's task", async () => {
      await as(USER_A, A)("get", `/tasks/${TASK_B}`).expect(404)
    })

    it("cannot change or delete another tenant's task, and the row is untouched", async () => {
      await as(USER_A, A)("patch", `/tasks/${TASK_B}`).send({ title: "hijacked" }).expect(404)
      await as(USER_A, A)("delete", `/tasks/${TASK_B}`)
      expect(sql(`SELECT title FROM tasks WHERE id = '${TASK_B}'`)).toBe("Task B")
    })

    it("refuses a task linked to another tenant's project", async () => {
      await as(USER_A, A)("post", "/tasks").send({ title: "x", project_id: PROJECT_B }).expect(400)
    })

    it("refuses another tenant's header", async () => {
      await as(USER_A, A)("get", "/tasks").set("x-tenant-id", B).expect(403)
    })

    it("lets a tenant create and read its own task", async () => {
      const { body } = await as(USER_B, B)("post", "/tasks").send({ title: "Mine", project_id: PROJECT_B }).expect(201)
      expect(body.tenant_id).toBe(B)
      sql(`DELETE FROM tasks WHERE id = '${body.id}'`)
    })
  })

  describe('when a query forgets .eq("tenant_id")', () => {
    /** Runs as tenant A with no tenant filter anywhere, like a forgotten .eq would. */
    const asTenantA = async <T>(work: () => PromiseLike<T>): Promise<Awaited<T>> => {
      return supabase.runInScope(supabase.createScope(A, USER_A), work) as Promise<Awaited<T>>
    }

    it("still reads only the caller's rows", async () => {
      const unscoped = await asTenantA(() => supabase.client.from("tasks").select("id"))
      expect(unscoped.error).toBeNull()
      expect(unscoped.data!.map((r) => r.id)).toEqual([TASK_A])

      // The service role, by contrast, sees both: this is what the scoped client is protecting against.
      const admin = await supabase.admin.from("tasks").select("id").in("id", [TASK_A, TASK_B])
      expect(admin.data).toHaveLength(2)
    })

    it("still updates and deletes only the caller's rows", async () => {
      await asTenantA(() =>
        supabase.client
          .from("tasks")
          .update({ title: "unscoped update" })
          .neq("id", "00000000-0000-4000-a000-000000000000"),
      )
      expect(sql(`SELECT title FROM tasks WHERE id = '${TASK_B}'`)).toBe("Task B")
      expect(sql(`SELECT title FROM tasks WHERE id = '${TASK_A}'`)).toBe("unscoped update")

      await asTenantA(() => supabase.client.from("tasks").delete().neq("id", "00000000-0000-4000-a000-000000000000"))
      expect(sql(`SELECT count(*) FROM tasks WHERE id = '${TASK_B}'`)).toBe("1")
      expect(sql(`SELECT count(*) FROM tasks WHERE id = '${TASK_A}'`)).toBe("0")
    })

    it("cannot write a row into another tenant", async () => {
      const { error } = await asTenantA(() => supabase.client.from("tasks").insert({ tenant_id: B, title: "planted" }))
      expect(error?.code).toBe("42501") // new row violates row-level security policy
      expect(sql(`SELECT count(*) FROM tasks WHERE title = 'planted'`)).toBe("0")
    })
  })

  it("refuses to run a tenant query with no tenant context instead of using the service role", async () => {
    // A separate instance has its own, empty, request store.
    const bare = new (SupabaseService as unknown as new (c: unknown) => SupabaseService)({
      get: (key: string) => process.env[key],
      getOrThrow: (key: string) => process.env[key],
    })
    bare.onModuleInit()
    expect(() => bare.client).toThrow(/No tenant context/)
  })
})
