import {
  Body,
  Controller,
  Get,
  Post,
  Patch,
  Param,
  Delete,
  UseGuards,
  Query,
  Headers,
  UseInterceptors,
  ParseUUIDPipe,
} from "@nestjs/common"
import { ApiTags, ApiOperation, ApiBearerAuth, ApiHeader } from "@nestjs/swagger"
import { TaskService } from "./task.service"
import { NewTaskDto, TaskQueryDto, UpdateTaskDto } from "./dto/task.dto"
import { TenantGuard } from "../common/guards/tenant.guard"
import { JwtAuthGuard } from "../auth/guards/jwt-auth.guard"
import { MANAGEMENT_ROLES, Roles } from "../common/decorators/roles.decorator"
import { RolesGuard } from "../common/guards/roles.guard"
import { ContactPrivacyInterceptor } from "../common/interceptors/contact-privacy.interceptor"

@ApiTags("tasks")
@ApiBearerAuth()
@ApiHeader({ name: "x-tenant-id", required: true })
@UseGuards(JwtAuthGuard, TenantGuard, RolesGuard)
@UseInterceptors(ContactPrivacyInterceptor)
@Controller("tasks")
export class TaskController {
  constructor(private readonly taskService: TaskService) {}

  @Post()
  @ApiOperation({ summary: "Create a new task" })
  create(@Body() newTaskDto: NewTaskDto, @Headers("x-tenant-id") tenantId: string) {
    return this.taskService.create(tenantId, newTaskDto)
  }

  @Get()
  @ApiOperation({ summary: "Get all tasks for tenant" })
  findAll(@Headers("x-tenant-id") tenantId: string, @Query() query: TaskQueryDto) {
    return this.taskService.findAll(tenantId, query)
  }

  @Get("by-status")
  @ApiOperation({ summary: "Get tasks grouped by status" })
  getTasksByStatus(@Headers("x-tenant-id") tenantId: string) {
    return this.taskService.getTasksByStatus(tenantId)
  }

  @Get(":id")
  @ApiOperation({ summary: "Get task by ID" })
  findOne(@Headers("x-tenant-id") tenantId: string, @Param("id", ParseUUIDPipe) id: string) {
    return this.taskService.findOne(tenantId, id)
  }

  @Patch(":id")
  @ApiOperation({ summary: "Update task" })
  update(
    @Headers("x-tenant-id") tenantId: string,
    @Param("id", ParseUUIDPipe) id: string,
    @Body() updateTaskDto: UpdateTaskDto,
  ) {
    return this.taskService.update(tenantId, id, updateTaskDto)
  }

  @Delete(":id")
  @Roles(...MANAGEMENT_ROLES)
  @ApiOperation({ summary: "Delete task" })
  remove(@Headers("x-tenant-id") tenantId: string, @Param("id", ParseUUIDPipe) id: string) {
    return this.taskService.remove(tenantId, id)
  }
}
