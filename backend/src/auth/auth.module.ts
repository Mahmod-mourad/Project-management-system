import { Module } from "@nestjs/common"
import { ConfigService } from "@nestjs/config"
import { JwtModule, type JwtSignOptions } from "@nestjs/jwt"
import { PassportModule } from "@nestjs/passport"

import { SupabaseModule } from "../supabase/supabase.module"
import { AccountService } from "./account.service"
import { AuthController } from "./auth.controller"
import { AuthService } from "./auth.service"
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
          // A duration string such as "7d". The type is a template-literal union, so a plain string needs the cast.
          expiresIn: configService.get<string>("JWT_EXPIRES_IN", "7d") as JwtSignOptions["expiresIn"],
        },
      }),
    }),
  ],
  controllers: [AuthController],
  // SupabaseStrategy was registered here too: a second authentication path,
  // verifying tokens against Supabase directly, that no guard ever selected.
  // Nothing in the app could reach it.
  providers: [AuthService, AccountService, JwtStrategy],
  // JwtModule is exported so the notification gateway can verify the token on a
  // socket handshake. Registering it a second time there would configure a second
  // signing secret and let the two disagree.
  exports: [AuthService, PassportModule, JwtModule],
})
export class AuthModule {}
