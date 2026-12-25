import { Module } from "@nestjs/common"
import { ConfigModule, ConfigService } from "@nestjs/config"
import { APP_FILTER, APP_GUARD, APP_INTERCEPTOR } from "@nestjs/core"
import { DatabaseScopeInterceptor } from "./common/interceptors/database-scope.interceptor"
import { ThrottlerModule } from "@nestjs/throttler"
import { ClientThrottlerGuard } from "./common/client-throttler.guard"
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
    ThrottlerModule.forRootAsync({
      inject: [ConfigService],
      useFactory: (config: ConfigService) => [
        { ttl: 60_000, limit: Number(config.get("THROTTLE_LIMIT")) || DEFAULT_THROTTLE_LIMIT },
      ],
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
    { provide: APP_INTERCEPTOR, useClass: DatabaseScopeInterceptor },
  ],
})
export class AppModule {}
