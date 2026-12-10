import { ExecutionContext, HttpException } from "@nestjs/common"

import { clientNetwork, LoginRateLimitGuard } from "./login-rate-limit.guard"

const attempt = (guard: LoginRateLimitGuard, ip: string, email: unknown) =>
  guard.canActivate({
    switchToHttp: () => ({ getRequest: () => ({ ip, body: { email } }) }),
  } as unknown as ExecutionContext)

describe("LoginRateLimitGuard", () => {
  it("counts a whole IPv6 /64 as one client", () => {
    expect(clientNetwork("2001:db8:1:2:aaaa::1")).toBe(clientNetwork("2001:0db8:0001:0002::9"))
    expect(clientNetwork("2001:db8:1:3::1")).not.toBe(clientNetwork("2001:db8:1:2::1"))
    expect(clientNetwork("::ffff:10.0.0.1")).toBe("::ffff:10.0.0.1")
    expect(clientNetwork("10.0.0.1")).toBe("10.0.0.1")
  })

  it("stays blocked however many new emails a blocked address sends", () => {
    const guard = new LoginRateLimitGuard()
    for (let n = 0; n < 100; n++) attempt(guard, "10.0.0.1", `user${n}@example.com`)

    for (let n = 0; n < 11_000; n++) {
      expect(() => attempt(guard, "10.0.0.1", `flood${n}@example.com`)).toThrow(HttpException)
    }
  })

  it("counts a signed-in user across addresses", () => {
    const guard = new LoginRateLimitGuard()
    const from = (ip: string) =>
      guard.canActivate({
        switchToHttp: () => ({ getRequest: () => ({ ip, user: { id: "user-1" }, body: {} }) }),
      } as unknown as ExecutionContext)
    for (let n = 0; n < 10; n++) from(`10.0.0.${n}`)

    expect(() => from("10.0.1.1")).toThrow(HttpException)
  })

  it("does not fail on an email that is not a string", () => {
    expect(attempt(new LoginRateLimitGuard(), "10.0.0.1", { toString: 1 })).toBe(true)
  })

  it("lets the address try again after fifteen minutes", () => {
    jest.useFakeTimers()
    const guard = new LoginRateLimitGuard()
    for (let n = 0; n < 10; n++) attempt(guard, "10.0.0.1", "a@example.com")
    expect(() => attempt(guard, "10.0.0.1", "a@example.com")).toThrow(HttpException)

    jest.advanceTimersByTime(15 * 60 * 1000)

    expect(attempt(guard, "10.0.0.1", "a@example.com")).toBe(true)
    jest.useRealTimers()
  })
})
