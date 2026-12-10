import { Controller, Get, Headers, Request, UseGuards } from "@nestjs/common"
import { ApiBearerAuth, ApiHeader, ApiOperation, ApiTags } from "@nestjs/swagger"
import { JwtAuthGuard } from "../auth/guards/jwt-auth.guard"
import { TenantGuard } from "../common/guards/tenant.guard"
import { DashboardService } from "./dashboard.service"

@ApiTags("dashboard")
@ApiBearerAuth()
@ApiHeader({ name: "x-tenant-id", required: true })
@UseGuards(JwtAuthGuard, TenantGuard)
@Controller("dashboard")
export class DashboardController {
  constructor(private readonly dashboardService: DashboardService) {}

  @Get("summary")
  @ApiOperation({ summary: "Counts for the tenant and for the caller" })
  summary(@Headers("x-tenant-id") tenantId: string, @Request() req: { user: { id: string } }) {
    return this.dashboardService.summary(tenantId, req.user.id)
  }
}
