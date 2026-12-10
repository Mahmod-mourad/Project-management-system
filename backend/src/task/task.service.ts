import { Injectable, NotFoundException } from "@nestjs/common"
import { containsPattern } from "../common/search"
import { assertInTenant } from "../common/tenant-references"
import { SupabaseService } from "../supabase/supabase.service"
import { CreateTaskDto, TaskQueryDto, UpdateTaskDto } from "./dto/task.dto"

@Injectable()
export class TaskService {
  constructor(private supabaseService: SupabaseService) {}

  async create(tenantId: string, createTaskDto: CreateTaskDto) {
    await this.assertReferences(tenantId, createTaskDto)

    const { data, error } = await this.supabaseService.client
      .from("tasks")
      .insert({ ...createTaskDto, tenant_id: tenantId })
      .select()
      .single()

    if (error) throw error
    return data
  }

  async findAll(tenantId: string, { project_id, assignee_id, status, q, limit, offset = 0 }: TaskQueryDto = {}) {
    let query = this.supabaseService.client
      .from("tasks")
      .select(`
        *,
        project:projects(id, name),
        assignee:profiles!tasks_assignee_id_fkey(id, full_name, email)
      `)
      .eq("tenant_id", tenantId)

    if (project_id) query = query.eq("project_id", project_id)
    if (assignee_id) query = query.eq("assignee_id", assignee_id)
    if (status) query = query.eq("status", status)
    if (q) query = query.ilike("title", containsPattern(q))

    // The id breaks ties, so no row is skipped or repeated between two pages.
    let ordered = query.order("created_at", { ascending: false }).order("id")
    if (limit) ordered = ordered.range(offset, offset + limit - 1)

    const { data, error } = await ordered

    if (error) throw error
    return data
  }

  async findOne(tenantId: string, id: string) {
    const { data, error } = await this.supabaseService.client
      .from("tasks")
      .select(`
        *,
        project:projects(id, name),
        assignee:profiles!tasks_assignee_id_fkey(id, full_name, email, avatar_url)
      `)
      .eq("tenant_id", tenantId)
      .eq("id", id)
      .single()

    if (error) throw new NotFoundException("Task not found")
    return data
  }

  async update(tenantId: string, id: string, updateTaskDto: UpdateTaskDto) {
    await this.assertReferences(tenantId, updateTaskDto)

    const { data, error } = await this.supabaseService.client
      .from("tasks")
      .update(updateTaskDto)
      .eq("tenant_id", tenantId)
      .eq("id", id)
      .select()
      .single()

    if (error) throw error
    return data
  }

  async remove(tenantId: string, id: string) {
    const { error } = await this.supabaseService.client.from("tasks").delete().eq("tenant_id", tenantId).eq("id", id)

    if (error) throw error
    return { message: "Task deleted successfully" }
  }

  async getTasksByStatus(tenantId: string) {
    const { data, error } = await this.supabaseService.client.from("tasks").select("status").eq("tenant_id", tenantId)

    if (error) throw error

    const statusCounts = data.reduce<Record<string, number>>((acc, task) => {
      acc[task.status] = (acc[task.status] || 0) + 1
      return acc
    }, {})

    return statusCounts
  }

  private async assertReferences(tenantId: string, task: UpdateTaskDto) {
    const { client } = this.supabaseService
    await assertInTenant(client, tenantId, "projects", "project_id", task.project_id)
    await assertInTenant(client, tenantId, "profiles", "assignee_id", task.assignee_id)
  }
}
