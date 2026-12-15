import { CanActivate, ExecutionContext, HttpException, HttpStatus, Injectable } from "@nestjs/common"

const WINDOW_MS = 15 * 60 * 1000
const PER_ACCOUNT = 10
const PER_ADDRESS = 100
const MAX_KEYS = 10_000

/**
 * One IPv6 customer normally holds a whole /64, so counting single addresses
 * would give them as many fresh limits as they like.
 */
export function clientNetwork(ip: string): string {
  if (!ip.includes(":") || ip.includes(".")) return ip

  const [head, tail] = ip.split("::")
  const left = head ? head.split(":") : []
  const right = tail ? tail.split(":") : []
  const gap = tail === undefined ? 0 : Math.max(0, 8 - left.length - right.length)
  const groups = [...left, ...Array<string>(gap).fill("0"), ...right]

  return `${groups
    .slice(0, 4)
    .map((group) => parseInt(group, 16).toString(16))
    .join(":")}::/64`
}

/**
 * Limits password attempts per address and account, and per address overall.
 *
 * The account limit includes the address so that a stranger cannot lock someone
 * else out. Successful sign-ins count too. Counts are held in memory: they are
 * per process and reset on restart, which is enough for one instance and not
 * for several.
 */
@Injectable()
export class LoginRateLimitGuard implements CanActivate {
  private readonly attempts = new Map<string, { count: number; resetsAt: number }>()

  canActivate(context: ExecutionContext): boolean {
    const request = context.switchToHttp().getRequest()
    const address = clientNetwork(String(request.ip ?? "unknown"))
    // Guards run before validation, so the body can be anything at all.
    const raw: unknown = request.body?.email
    const email = typeof raw === "string" ? raw.trim().toLowerCase().slice(0, 254) : ""

    // Address first: once it is blocked, new emails create no new entries, so
    // nobody can flood the map to push their own counters out of it.
    this.count(`address:${address}`, PER_ADDRESS)
    // A signed-in caller confirming a password is counted by who they are, from
    // anywhere: only the holder of their token can reach that counter.
    const userId: unknown = request.user?.id
    this.count(userId ? `user:${userId}` : `account:${address}:${email}`, PER_ACCOUNT)
    return true
  }

  private count(key: string, limit: number): void {
    const now = Date.now()
    let entry = this.attempts.get(key)

    if (!entry || entry.resetsAt <= now) {
      this.makeRoom(now)
      entry = { count: 0, resetsAt: now + WINDOW_MS }
      this.attempts.set(key, entry)
    }

    if (++entry.count > limit) {
      throw new HttpException("Too many sign-in attempts. Try again later.", HttpStatus.TOO_MANY_REQUESTS)
    }
  }

  private makeRoom(now: number): void {
    if (this.attempts.size < MAX_KEYS) return

    for (const [key, entry] of this.attempts) {
      if (entry.resetsAt <= now) this.attempts.delete(key)
    }
    // Everything is still live: drop the oldest rather than grow without limit.
    const oldest = this.attempts.keys().next().value
    if (this.attempts.size >= MAX_KEYS && oldest !== undefined) this.attempts.delete(oldest)
  }
}
