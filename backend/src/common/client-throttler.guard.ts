import { Injectable } from "@nestjs/common"
import { ThrottlerGuard } from "@nestjs/throttler"
import { clientNetwork } from "../auth/guards/login-rate-limit.guard"

/**
 * The global request limit, keyed by client network rather than raw address, so
 * one IPv6 customer holding a /64 cannot dodge it by rotating addresses.
 *
 * Counts live in the throttler's storage, in memory by default: per process, so
 * with several instances (or serverless) each keeps its own and the effective
 * limit is higher than configured. Pass a shared `storage` (for example a Redis
 * one) to ThrottlerModule to make it global.
 */
@Injectable()
export class ClientThrottlerGuard extends ThrottlerGuard {
  protected async getTracker(req: Record<string, unknown>): Promise<string> {
    return clientNetwork(String(req.ip ?? "unknown"))
  }
}
