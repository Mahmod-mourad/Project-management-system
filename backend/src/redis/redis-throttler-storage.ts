import { Logger } from "@nestjs/common"
import { ThrottlerStorageService, type ThrottlerStorage } from "@nestjs/throttler"
import type Redis from "ioredis"

// Counts hits in a fixed window; once over the limit, optionally blocks for a while.
// Returns: hits, ms until the window ends, blocked (0/1), ms until the block ends.
const INCREMENT = `
local blockKey = KEYS[1] .. ':blocked'
local blockTtl = redis.call('PTTL', blockKey)
if blockTtl > 0 then
  local current = tonumber(redis.call('GET', KEYS[1]) or '0')
  return {current, redis.call('PTTL', KEYS[1]), 1, blockTtl}
end
local hits = redis.call('INCR', KEYS[1])
if hits == 1 then redis.call('PEXPIRE', KEYS[1], ARGV[1]) end
local ttl = redis.call('PTTL', KEYS[1])
local blocked = 0
local blockMs = tonumber(ARGV[3])
if hits > tonumber(ARGV[2]) then
  blocked = 1
  if blockMs > 0 then
    redis.call('SET', blockKey, '1', 'PX', blockMs)
  else
    blockMs = ttl
  end
end
return {hits, ttl, blocked, blocked == 1 and blockMs or 0}
`

type ThrottlerStorageRecord = Awaited<ReturnType<ThrottlerStorage["increment"]>>

/**
 * The throttler's counters in Redis, so the request limit is shared by every
 * instance. Falls back to the throttler's own in-memory storage if Redis
 * cannot answer, so an outage degrades the limit to per instance instead of
 * failing every request.
 */
export class RedisThrottlerStorage implements ThrottlerStorage {
  private readonly logger = new Logger(RedisThrottlerStorage.name)
  private readonly fallback = new ThrottlerStorageService()

  constructor(private readonly redis: Redis) {}

  async increment(
    key: string,
    ttl: number,
    limit: number,
    blockDuration: number,
    throttlerName: string,
  ): Promise<ThrottlerStorageRecord> {
    try {
      const [totalHits, ttlMs, blocked, blockMs] = (await this.redis.eval(
        INCREMENT,
        1,
        `pms:throttle:${throttlerName}:${key}`,
        ttl,
        limit,
        blockDuration,
      )) as number[]
      return {
        totalHits,
        timeToExpire: Math.ceil(Math.max(ttlMs, 0) / 1000),
        isBlocked: blocked === 1,
        timeToBlockExpire: Math.ceil(Math.max(blockMs, 0) / 1000),
      }
    } catch (error) {
      this.logger.warn(`Redis unavailable, throttling in memory: ${(error as Error).message}`)
      return this.fallback.increment(key, ttl, limit, blockDuration, throttlerName)
    }
  }
}
