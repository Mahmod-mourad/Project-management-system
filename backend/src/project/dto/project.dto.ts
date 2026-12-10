import { IsString, IsOptional, IsEnum, IsDateString, IsArray, IsUUID } from "class-validator"
import { ApiProperty, PartialType } from "@nestjs/swagger"
import { PageQueryDto } from "../../common/dto/page.dto"

export enum ProjectStatus {
  PLANNING = "planning",
  IN_PROGRESS = "in_progress",
  ON_HOLD = "on_hold",
  COMPLETED = "completed",
  CANCELLED = "cancelled",
}

export enum ProjectPriority {
  LOW = "low",
  MEDIUM = "medium",
  HIGH = "high",
  URGENT = "urgent",
}

export class CreateProjectDto {
  @ApiProperty()
  @IsString()
  name: string

  @ApiProperty({ required: false })
  @IsOptional()
  @IsString()
  description?: string

  @ApiProperty({ enum: ProjectStatus, default: ProjectStatus.PLANNING })
  @IsOptional()
  @IsEnum(ProjectStatus)
  status?: ProjectStatus

  @ApiProperty({ enum: ProjectPriority, default: ProjectPriority.MEDIUM })
  @IsOptional()
  @IsEnum(ProjectPriority)
  priority?: ProjectPriority

  @ApiProperty({ required: false })
  @IsOptional()
  @IsDateString()
  start_date?: string

  @ApiProperty({ required: false })
  @IsOptional()
  @IsDateString()
  end_date?: string

  @ApiProperty({ required: false })
  @IsOptional()
  @IsUUID()
  manager_id?: string

  @ApiProperty({ required: false, type: [String] })
  @IsOptional()
  @IsArray()
  // "all", matching manager_id and every other id field on these DTOs. This one
  // alone demanded version 4, so an id every other endpoint accepted was
  // rejected here.
  @IsUUID("all", { each: true })
  team_member_ids?: string[]
}

export class UpdateProjectDto extends PartialType(CreateProjectDto) {}

/** What POST accepts: see NewTaskDto for why the id may be named. */
export class NewProjectDto extends CreateProjectDto {
  @ApiProperty({ required: false })
  @IsOptional()
  @IsUUID()
  id?: string
}

export class ProjectQueryDto extends PageQueryDto {
  @ApiProperty({ enum: ProjectStatus, required: false })
  @IsOptional()
  @IsEnum(ProjectStatus)
  status?: ProjectStatus
}
