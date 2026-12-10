import { Module } from "@nestjs/common"
import { ConfigModule } from "@nestjs/config"
import { APP_FILTER } from "@nestjs/core"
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

@Module({
  imports: [
    ConfigModule.forRoot({
      isGlobal: true,
      envFilePath: ".env",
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
  providers: [{ provide: APP_FILTER, useClass: DatabaseExceptionFilter }],
})
export class AppModule {}
