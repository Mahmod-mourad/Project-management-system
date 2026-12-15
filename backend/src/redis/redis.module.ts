import { Global, Logger, Module, type OnModuleDestroy, Inject } from "@nestjs/common"
import { ConfigService } from "@nestjs/config"
import Redis from "ioredis"

export const REDIS = Symbol("REDIS")

/**
 * One shared Redis connection, or null when REDIS_URL is not set. Everything that
 * uses it (the sign-in limiter, the request throttler) falls back to counting in
 * memory when it is null, so Redis stays optional for local development.
 */
@Global()
@Module({
  providers: [
    {
      provide: REDIS,
      inject: [ConfigService],
      useFactory: (config: ConfigService): Redis | null => {
        const url = config.get<string>("REDIS_URL")
        if (!url) return null
        const client = new Redis(url, {
          maxRetriesPerRequest: 1,
          connectTimeout: 2000,
          commandTimeout: 500,
        })
        // Without a listener ioredis throws on every connection error.
        client.on("error", (error) => new Logger("Redis").warn(`Redis error: ${error.message}`))
        return client
      },
    },
  ],
  exports: [REDIS],
})
export class RedisModule implements OnModuleDestroy {
  constructor(@Inject(REDIS) private readonly redis: Redis | null) {}

  async onModuleDestroy() {
    await this.redis?.quit().catch(() => undefined)
  }
}
