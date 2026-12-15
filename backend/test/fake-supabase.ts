/**
 * An in-memory stand-in for the parts of supabase-js the API uses.
 *
 * It exists so the HTTP tests can run the real guards, pipes, services and
 * filters. Filters on embedded tables ("tasks.tenant_id") are recorded but not
 * applied, because it does not do joins.
 */

export type Row = Record<string, unknown>
export type DbError = { code: string; message: string }

type Result = { data: unknown; error: DbError | null; count?: number }

const NO_ROWS: DbError = { code: "PGRST116", message: "no rows returned" }

export class FakeSupabase {
  tables: Record<string, Row[]> = {}
  writes: { table: string; op: string; values?: unknown }[] = []
  filters: { table: string; column: string; value: unknown }[] = []
  private failures = new Map<string, DbError>()
  private nextId = 1

  passwordAccepted: (email: string, password: string) => string | null = () => null
  authCalls: { op: "updatePassword" | "deleteUser"; id: string; password?: string }[] = []

  private readFailures = new Map<string, DbError>()
  /** The next removal of a sign-in fails with this error. */
  authDeleteError: DbError | null = null

  /** The next read of this table fails with this error. */
  failNextRead(table: string, error: DbError) {
    this.readFailures.set(table, error)
  }

  takeReadFailure(table: string): DbError | undefined {
    const error = this.readFailures.get(table)
    this.readFailures.delete(table)
    return error
  }

  /** The next write to this table (or the next of one kind of write) fails with this error. */
  failNextWrite(table: string, error: DbError, op?: "insert" | "update" | "delete") {
    this.failures.set(op ? `${table}:${op}` : table, error)
  }

  takeFailure(table: string, op: string): DbError | undefined {
    const key = this.failures.has(`${table}:${op}`) ? `${table}:${op}` : table
    const error = this.failures.get(key)
    this.failures.delete(key)
    return error
  }

  newId(): string {
    return `99999999-0000-4000-a000-${String(this.nextId++).padStart(12, "0")}`
  }

  readonly client = {
    from: (table: string) => new Query(this, table),
    auth: {
      admin: {
        signOut: async () => ({ error: null }),
        getUserById: async (id: string) => ({ data: { user: { id, email: `${id}@auth.example.com` } }, error: null }),
        updateUserById: async (id: string, changes: { password: string }) => {
          this.authCalls.push({ op: "updatePassword", id, password: changes.password })
          return { error: null }
        },
        deleteUser: async (id: string) => {
          const error = this.authDeleteError
          this.authDeleteError = null
          if (error) return { error }
          this.authCalls.push({ op: "deleteUser", id })
          // The database removes the profile with its sign-in (ON DELETE CASCADE).
          this.tables.profiles = (this.tables.profiles ?? []).filter((row) => row.id !== id)
          return { error: null }
        },
      },
    },
  }

  /** Both the scoped and the service role connection are the same in-memory database here. */
  get admin() {
    return this.client
  }

  /** Records who each request was bound to, so tests can assert the guard sets the scope. */
  tenantContexts: { tenantId: string; userId: string }[] = []

  createScope(tenantId: string, userId: string) {
    this.tenantContexts.push({ tenantId, userId })
    return null
  }

  runInScope<T>(_scope: unknown, work: () => T): T {
    return work()
  }

  createAuthClient() {
    return {
      auth: {
        signInWithPassword: async ({ email, password }: { email: string; password: string }) => {
          const id = this.passwordAccepted(email, password)
          return id
            ? { data: { user: { id, email } }, error: null }
            : { data: {}, error: { message: "Invalid login credentials" } }
        },
      },
    }
  }
}

class Query implements PromiseLike<Result> {
  private op: "select" | "insert" | "update" | "delete" = "select"
  private values: unknown
  private matchers: ((row: Row) => boolean)[] = []
  private one = false
  private optional = false
  private countOnly = false
  private window?: [number, number]

  constructor(
    private db: FakeSupabase,
    private table: string,
  ) {}

  select(_columns?: string, options?: { count?: "exact"; head?: boolean }) {
    this.countOnly = options?.head ?? false
    return this
  }

  insert(values: Row | Row[]) {
    this.op = "insert"
    this.values = values
    return this
  }

  update(values: Row) {
    this.op = "update"
    this.values = values
    return this
  }

  delete() {
    this.op = "delete"
    return this
  }

  eq(column: string, value: unknown) {
    this.db.filters.push({ table: this.table, column, value })
    if (!column.includes(".")) this.matchers.push((row) => row[column] === value)
    return this
  }

  in(column: string, values: unknown[]) {
    this.matchers.push((row) => values.includes(row[column]))
    return this
  }

  neq(column: string, value: unknown) {
    this.matchers.push((row) => row[column] !== value)
    return this
  }

  /** Like SQL, a null column is never less than anything. */
  lt(column: string, value: string) {
    this.matchers.push((row) => typeof row[column] === "string" && (row[column] as string) < value)
    return this
  }

  /** `%` and `_` are wildcards unless a backslash is in front of them. */
  ilike(column: string, pattern: string) {
    const source = pattern.replace(/\\(.)|(%)|(_)|([.*+?^${}()|[\]\\])/g, (_all, literal, any, one, special) => {
      if (literal !== undefined) return literal.replace(/[.*+?^${}()|[\]\\]/g, "\\$&")
      if (any) return ".*"
      if (one) return "."
      return `\\${special}`
    })
    const matches = new RegExp(`^${source}$`, "i")
    this.matchers.push((row) => matches.test(String(row[column] ?? "")))
    return this
  }

  range(from: number, to: number) {
    this.window = [from, to]
    return this
  }

  order() {
    return this
  }

  single() {
    this.one = true
    return this
  }

  maybeSingle() {
    this.one = true
    this.optional = true
    return this
  }

  then<A = Result, B = never>(
    resolve?: ((value: Result) => A | PromiseLike<A>) | null,
    reject?: ((reason: unknown) => B | PromiseLike<B>) | null,
  ): PromiseLike<A | B> {
    return Promise.resolve(this.run()).then(resolve, reject)
  }

  private run(): Result {
    const rows = (this.db.tables[this.table] ??= [])
    const matched = rows.filter((row) => this.matchers.every((matches) => matches(row)))

    const broken = this.op === "select" ? this.db.takeReadFailure(this.table) : undefined
    if (broken) return { data: null, error: broken }

    if (this.op === "select" && this.countOnly) return { data: null, error: null, count: matched.length }
    if (this.op === "select" && this.window) return this.shape(matched.slice(this.window[0], this.window[1] + 1))
    if (this.op === "select") return this.shape(matched)
    // PostgREST changes nothing and returns no row for an update with no columns.
    if (this.op === "update" && Object.keys(this.values as Row).length === 0) return this.shape([])

    const failure = this.db.takeFailure(this.table, this.op)
    if (failure) return { data: null, error: failure }
    this.db.writes.push({ table: this.table, op: this.op, values: this.values })

    if (this.op === "insert") {
      const taken = ([] as Row[])
        .concat(this.values as Row[])
        .some((row) => row.id && rows.some((r) => r.id === row.id))
      if (taken) return { data: null, error: { code: "23505", message: "duplicate key" } }
      const added = ([] as Row[]).concat(this.values as Row[]).map((row) => ({ id: this.db.newId(), ...row }))
      rows.push(...added)
      return this.shape(added)
    }

    if (this.op === "update") matched.forEach((row) => Object.assign(row, this.values))
    if (this.op === "delete") this.db.tables[this.table] = rows.filter((row) => !matched.includes(row))
    return this.shape(matched)
  }

  private shape(matched: Row[]): Result {
    if (!this.one) return { data: matched, error: null, count: matched.length }
    if (matched.length === 1) return { data: matched[0], error: null }
    // Like the real client, maybeSingle treats "no row" as an answer.
    return { data: null, error: this.optional && matched.length === 0 ? null : NO_ROWS }
  }
}
