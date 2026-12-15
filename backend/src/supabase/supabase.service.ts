import { Injectable, Logger, type OnModuleInit } from "@nestjs/common"
import { ConfigService } from "@nestjs/config"
import { JwtService } from "@nestjs/jwt"
import { createClient, type SupabaseClient } from "@supabase/supabase-js"
import { AsyncLocalStorage } from "node:async_hooks"

/** How long a request's database token lives. A request that outlasts it fails closed. */
const TOKEN_TTL_SECONDS = 120

/** A request's tenant-scoped database connection. */
export interface DatabaseScope {
  client: SupabaseClient
}

const NO_SESSION = { auth: { autoRefreshToken: false, persistSession: false } }

/**
 * The two ways this API talks to the database.
 *
 * `client` is what almost every service uses. Once a request has passed
 * TenantGuard it is a client that sends a short-lived token naming the caller
 * and their tenant, signed with SUPABASE_JWT_SECRET. PostgREST verifies it and
 * runs the query as the `authenticated` role, so the row level security
 * policies from scripts/08 apply: a query that forgets .eq("tenant_id") still
 * only sees the caller's tenant.
 *
 * `admin` is the service role, which bypasses row level security. It is for
 * the few operations that cannot belong to one tenant: signing in (the tenant is
 * not known yet), the profile lookup that authenticates a token, the Supabase
 * auth admin API, and the platform administrator's cross-tenant work. Anything
 * that uses it says so in its code, and nothing else should.
 *
 * Without SUPABASE_JWT_SECRET (local development, older deployments) `client`
 * is the service role too and nothing is enforced by the database; a warning is
 * logged at start-up. With it set, using `client` outside a tenant request
 * throws instead of silently falling back to the service role.
 */
@Injectable()
export class SupabaseService implements OnModuleInit {
  private readonly logger = new Logger(SupabaseService.name)
  private readonly requests = new AsyncLocalStorage<DatabaseScope>()
  private service!: SupabaseClient
  private url!: string
  private anonKey?: string
  private jwtSecret?: string
  private readonly jwt = new JwtService()

  constructor(private configService: ConfigService) {}

  onModuleInit() {
    const supabaseUrl = this.configService.get<string>("SUPABASE_URL")
    const supabaseServiceKey = this.configService.get<string>("SUPABASE_SERVICE_ROLE_KEY")

    if (!supabaseUrl || !supabaseServiceKey) {
      throw new Error("Supabase configuration is missing")
    }

    this.url = supabaseUrl
    this.service = createClient(supabaseUrl, supabaseServiceKey, NO_SESSION)
    this.jwtSecret = this.configService.get<string>("SUPABASE_JWT_SECRET") || undefined
    this.anonKey = this.configService.get<string>("SUPABASE_ANON_KEY") || undefined

    if (this.jwtSecret && !this.anonKey) {
      throw new Error("SUPABASE_ANON_KEY is required when SUPABASE_JWT_SECRET is set")
    }
    if (!this.jwtSecret) {
      this.logger.warn(
        "SUPABASE_JWT_SECRET is not set: queries run as the service role and row level security is NOT enforced for this API",
      )
    }
  }

  /** True when queries made through `client` are checked by row level security. */
  get enforcesRowLevelSecurity(): boolean {
    return Boolean(this.jwtSecret)
  }

  /** The service role. Bypasses row level security; see the class comment for who may use it. */
  get admin(): SupabaseClient {
    return this.service
  }

  /** The caller's tenant-scoped client for the current request. */
  get client(): SupabaseClient {
    if (!this.jwtSecret) return this.service

    const scoped = this.requests.getStore()?.client
    if (!scoped) {
      throw new Error("No tenant context: this query must run after TenantGuard, or use `admin` explicitly")
    }
    return scoped
  }

  /**
   * The database connection for one request of this user in this tenant. Made by
   * TenantGuard once the caller has been checked against the tenant, and
   * activated for the handler by DatabaseScopeInterceptor through runInScope.
   * Null when row level security is not enforced.
   */
  createScope(tenantId: string, userId: string): DatabaseScope | null {
    if (!this.jwtSecret) return null

    const token = this.jwt.sign(
      { role: "authenticated", aud: "authenticated", sub: userId, tenant_id: tenantId },
      { secret: this.jwtSecret, expiresIn: TOKEN_TTL_SECONDS },
    )
    const client = createClient(this.url, this.anonKey!, {
      ...NO_SESSION,
      global: { headers: { Authorization: `Bearer ${token}` } },
    })
    return { client }
  }

  /** Runs `work` (and everything it awaits) with `client` resolving to the scope's client. */
  runInScope<T>(scope: DatabaseScope | null | undefined, work: () => T): T {
    return scope ? this.requests.run(scope, work) : work()
  }

  /**
   * A throwaway client for verifying a password.
   *
   * signInWithPassword stores the session on the client it is called on, and
   * every later request from that client goes out with the signed-in user's
   * token instead of the service role key. Calling it on the shared client
   * therefore downgrades the whole application to whatever that user can do.
   * This client is used for the one call and dropped.
   */
  createAuthClient(): SupabaseClient {
    return createClient(
      this.configService.getOrThrow<string>("SUPABASE_URL"),
      this.configService.getOrThrow<string>("SUPABASE_SERVICE_ROLE_KEY"),
      NO_SESSION,
    )
  }
}
