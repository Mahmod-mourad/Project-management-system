import { Module } from "@nestjs/common"
import { ConfigModule, ConfigService } from "@nestjs/config"
import { APP_FILTER, APP_GUARD } from "@nestjs/core"
import { ThrottlerModule } from "@nestjs/throttler"
import Redis from "ioredis"
import { ClientThrottlerGuard } from "./common/client-throttler.guard"
import { REDIS, RedisModule } from "./redis/redis.module"
import { RedisThrottlerStorage } from "./redis/redis-throttler-storage"
import { DatabaseExceptionFilter } from "./common/filters/database-exception.filter"
import { AuthModule } from "./auth/auth.module"
import { TenantModule } from "./tenant/tenant.module"
import { UserModule } from "./user/user.module"
import { ProjectModule } from "./project/project.module"
import { TaskModule } from "./task/task.module"
import { DashboardModule } from "./dashboard/dashboard.module"
import { NotificationModule } from "./notification/notification.module"
import { SupabaseModule } from "./supabase/supabase.module"
import { HealthController } from "./health/health.controller"
import { AppConfigController } from "./app-config/app-config.controller"

const DEFAULT_THROTTLE_LIMIT = 300

@Module({
  imports: [
    ConfigModule.forRoot({
      isGlobal: true,
      envFilePath: ".env",
    }),
    // Requests per client per minute across the API. Sign-in routes and the
    // account-sensitive ones are held to less with @Throttle on the route.
    RedisModule,
    ThrottlerModule.forRootAsync({
      imports: [RedisModule],
      inject: [ConfigService, REDIS],
      useFactory: (config: ConfigService, redis: Redis | null) => ({
        throttlers: [
          {
            ttl: 60_000,
            limit: Number(config.get("THROTTLE_LIMIT")) || DEFAULT_THROTTLE_LIMIT,
          },
        ],
        // Shared across instances when REDIS_URL is set; otherwise in memory, per process.
        ...(redis ? { storage: new RedisThrottlerStorage(redis) } : {}),
      }),
    }),
    SupabaseModule,
    AuthModule,
    TenantModule,
    UserModule,
    ProjectModule,
    TaskModule,
    NotificationModule,
    DashboardModule,
  ],
  controllers: [HealthController, AppConfigController],
  providers: [
    { provide: APP_FILTER, useClass: DatabaseExceptionFilter },
    { provide: APP_GUARD, useClass: ClientThrottlerGuard },
  ],
})
export class AppModule {}
