import {
  Body,
  Controller,
  Get,
  Post,
  Patch,
  Param,
  Delete,
  UseGuards,
  Headers,
  Query,
  UseInterceptors,
  ParseUUIDPipe,
} from "@nestjs/common"
import { ApiTags, ApiOperation, ApiBearerAuth, ApiHeader } from "@nestjs/swagger"
import { ProjectService } from "./project.service"
import { NewProjectDto, ProjectQueryDto, UpdateProjectDto } from "./dto/project.dto"
import { TenantGuard } from "../common/guards/tenant.guard"
import { JwtAuthGuard } from "../auth/guards/jwt-auth.guard"
import { MANAGEMENT_ROLES, Roles } from "../common/decorators/roles.decorator"
import { RolesGuard } from "../common/guards/roles.guard"
import { ContactPrivacyInterceptor } from "../common/interceptors/contact-privacy.interceptor"

@ApiTags("projects")
@ApiBearerAuth()
@ApiHeader({ name: "x-tenant-id", required: true })
@UseGuards(JwtAuthGuard, TenantGuard, RolesGuard)
@UseInterceptors(ContactPrivacyInterceptor)
@Controller("projects")
export class ProjectController {
  constructor(private readonly projectService: ProjectService) {}

  @Post()
  @Roles(...MANAGEMENT_ROLES)
  @ApiOperation({ summary: "Create a new project" })
  create(@Body() newProjectDto: NewProjectDto, @Headers("x-tenant-id") tenantId: string) {
    return this.projectService.create(tenantId, newProjectDto)
  }

  @Get()
  @ApiOperation({ summary: "Get all projects for tenant" })
  findAll(@Headers("x-tenant-id") tenantId: string, @Query() query: ProjectQueryDto) {
    return this.projectService.findAll(tenantId, query)
  }

  @Get(":id")
  @ApiOperation({ summary: "Get project by ID" })
  findOne(@Param("id", ParseUUIDPipe) id: string, @Headers("x-tenant-id") tenantId: string) {
    return this.projectService.findOne(tenantId, id)
  }

  @Get(":id/stats")
  @ApiOperation({ summary: "Get project statistics" })
  getStats(@Param("id", ParseUUIDPipe) id: string, @Headers("x-tenant-id") tenantId: string) {
    return this.projectService.getProjectStats(tenantId, id)
  }

  @Patch(":id")
  @Roles(...MANAGEMENT_ROLES)
  @ApiOperation({ summary: "Update project" })
  update(
    @Param("id", ParseUUIDPipe) id: string,
    @Body() updateProjectDto: UpdateProjectDto,
    @Headers("x-tenant-id") tenantId: string,
  ) {
    return this.projectService.update(tenantId, id, updateProjectDto)
  }

  @Delete(":id")
  @Roles(...MANAGEMENT_ROLES)
  @ApiOperation({ summary: "Delete project" })
  remove(@Param("id", ParseUUIDPipe) id: string, @Headers("x-tenant-id") tenantId: string) {
    return this.projectService.remove(tenantId, id)
  }
}
