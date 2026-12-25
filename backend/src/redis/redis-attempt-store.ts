import { Logger } from "@nestjs/common"
import type Redis from "ioredis"
import { InMemoryAttemptStore, type AttemptStore } from "../auth/guards/login-rate-limit.guard"

// INCR, and start the window on the first hit only, in one step.
const HIT = `
local count = redis.call('INCR', KEYS[1])
if count == 1 then redis.call('PEXPIRE', KEYS[1], ARGV[1]) end
return count
`

/**
 * Sign-in attempt counts in Redis, shared by every instance of the API.
 *
 * If Redis cannot answer, the attempt is counted in this process instead and a
 * warning is logged: sign-in keeps working and still has a limit, just a
 * per-instance one until Redis is back.
 */
export class RedisAttemptStore implements AttemptStore {
  private readonly logger = new Logger(RedisAttemptStore.name)
  private readonly fallback = new InMemoryAttemptStore()

  constructor(private readonly redis: Redis) {}

  async hit(key: string, windowMs: number): Promise<number> {
    try {
      return Number(await this.redis.eval(HIT, 1, `pms:login:${key}`, windowMs))
    } catch (error) {
      this.logger.warn(`Redis unavailable, counting in memory: ${(error as Error).message}`)
      return this.fallback.hit(key, windowMs)
    }
  }
}
