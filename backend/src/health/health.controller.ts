import { Controller, Get } from "@nestjs/common"
import { SkipThrottle } from "@nestjs/throttler"

// Uptime monitors poll this constantly; throttling them would report false outages.
@SkipThrottle()
@Controller("health")
export class HealthController {
  @Get()
  check() {
    return { status: "ok" }
  }
}
