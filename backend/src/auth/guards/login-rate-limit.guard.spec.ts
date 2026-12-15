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

  it("stays blocked however many new emails a blocked address sends", async () => {
    const guard = new LoginRateLimitGuard()
    for (let n = 0; n < 100; n++) await attempt(guard, "10.0.0.1", `user${n}@example.com`)

    for (let n = 0; n < 11_000; n++) {
      await expect(attempt(guard, "10.0.0.1", `flood${n}@example.com`)).rejects.toThrow(HttpException)
    }
  })

  it("counts a signed-in user across addresses", async () => {
    const guard = new LoginRateLimitGuard()
    const from = (ip: string) =>
      guard.canActivate({
        switchToHttp: () => ({ getRequest: () => ({ ip, user: { id: "user-1" }, body: {} }) }),
      } as unknown as ExecutionContext)
    for (let n = 0; n < 10; n++) await from(`10.0.0.${n}`)

    await expect(from("10.0.1.1")).rejects.toThrow(HttpException)
  })

  it("does not fail on an email that is not a string", async () => {
    await expect(attempt(new LoginRateLimitGuard(), "10.0.0.1", { toString: 1 })).resolves.toBe(true)
  })

  it("lets the address try again after fifteen minutes", async () => {
    jest.useFakeTimers()
    const guard = new LoginRateLimitGuard()
    for (let n = 0; n < 10; n++) await attempt(guard, "10.0.0.1", "a@example.com")
    await expect(attempt(guard, "10.0.0.1", "a@example.com")).rejects.toThrow(HttpException)

    jest.advanceTimersByTime(15 * 60 * 1000)

    await expect(attempt(guard, "10.0.0.1", "a@example.com")).resolves.toBe(true)
    jest.useRealTimers()
  })

  it("counts through a shared store when one is provided, so instances agree", async () => {
    const counts = new Map<string, number>()
    const shared = { hit: async (key: string) => counts.set(key, (counts.get(key) ?? 0) + 1).get(key)! }
    const first = new LoginRateLimitGuard(shared)
    const second = new LoginRateLimitGuard(shared)
    for (let n = 0; n < 10; n++) await attempt(n % 2 ? first : second, "10.0.0.1", "a@example.com")

    await expect(attempt(first, "10.0.0.1", "a@example.com")).rejects.toThrow(HttpException)
  })
})
