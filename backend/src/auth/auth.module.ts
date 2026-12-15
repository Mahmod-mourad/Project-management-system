import { Module } from "@nestjs/common"
import { ConfigService } from "@nestjs/config"
import { JwtModule } from "@nestjs/jwt"
import { PassportModule } from "@nestjs/passport"

import { SupabaseModule } from "../supabase/supabase.module"
import { AccountService } from "./account.service"
import { AuthController } from "./auth.controller"
import { AuthService } from "./auth.service"
import { InMemoryAttemptStore, LOGIN_ATTEMPT_STORE } from "./guards/login-rate-limit.guard"
import { REDIS } from "../redis/redis.module"
import { RedisAttemptStore } from "../redis/redis-attempt-store"
import type Redis from "ioredis"
import { JwtStrategy } from "./strategies/jwt.strategy"

@Module({
  imports: [
    SupabaseModule,
    PassportModule.register({ defaultStrategy: "jwt" }),
    JwtModule.registerAsync({
      inject: [ConfigService],
      useFactory: (configService: ConfigService) => ({
        secret: configService.getOrThrow<string>("JWT_SECRET"),
        signOptions: {
          expiresIn: configService.get<string>("JWT_EXPIRES_IN", "7d"),
        },
      }),
    }),
  ],
  controllers: [AuthController],
  // SupabaseStrategy was registered here too: a second authentication path,
  // verifying tokens against Supabase directly, that no guard ever selected.
  // Nothing in the app could reach it.
  providers: [
    AuthService,
    AccountService,
    JwtStrategy,
    {
      // Sign-in attempt counts: shared in Redis when REDIS_URL is set, per process otherwise.
      provide: LOGIN_ATTEMPT_STORE,
      inject: [REDIS],
      useFactory: (redis: Redis | null) => (redis ? new RedisAttemptStore(redis) : new InMemoryAttemptStore()),
    },
  ],
  // JwtModule is exported so the notification gateway can verify the token on a
  // socket handshake. Registering it a second time there would configure a second
  // signing secret and let the two disagree.
  exports: [AuthService, PassportModule, JwtModule],
})
export class AuthModule {}
