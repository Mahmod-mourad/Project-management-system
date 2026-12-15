import type { ConfigService } from "@nestjs/config"
import type { AuthService } from "../auth.service"
import { JwtStrategy } from "./jwt.strategy"

describe("JwtStrategy", () => {
  it("refuses to start without a JWT_SECRET instead of verifying with an undefined key", () => {
    const config = {
      get: () => undefined,
      getOrThrow: () => {
        throw new Error("Configuration key JWT_SECRET does not exist")
      },
    } as unknown as ConfigService
    expect(() => new JwtStrategy(config, {} as AuthService)).toThrow(/JWT_SECRET/)
  })
})
