import { Injectable } from "@nestjs/common"
import { insertOrRepeat } from "../common/repeatable-insert"
import { containsPattern } from "../common/search"
import { assertInTenant } from "../common/tenant-references"
import { SupabaseService } from "../supabase/supabase.service"
import { NewProjectDto, ProjectQueryDto, UpdateProjectDto } from "./dto/project.dto"

@Injectable()
export class ProjectService {
  constructor(private supabaseService: SupabaseService) {}

  /**
   * Creates a project and, if the request named any, its team.
   *
   * team_member_ids is a field on the DTO but never a column on projects. The
   * old code spread the whole DTO into the insert, so any request that actually
   * used the documented field failed on "column team_member_ids does not exist",
   * and project_members was never written by anything.
   */
  async create(tenantId: string, newProjectDto: NewProjectDto) {
    const { team_member_ids, ...projectColumns } = newProjectDto
    await this.assertManager(tenantId, projectColumns.manager_id)

    const data = await insertOrRepeat(this.supabaseService.client, "projects", tenantId, projectColumns)

    await this.replaceTeam(tenantId, data.id, team_member_ids)

    return data
  }

  async findAll(tenantId: string, { status, q, limit, offset = 0 }: ProjectQueryDto = {}) {
    let query = this.supabaseService.client
      .from("projects")
      .select(
        `
        *,
        tasks:tasks(count),
        team_members:project_members(
          user:profiles(id, full_name, email)
        )
      `,
      )
      .eq("tenant_id", tenantId)

    if (status) query = query.eq("status", status)
    if (q) query = query.ilike("name", containsPattern(q))

    // The id breaks ties, so no row is skipped or repeated between two pages.
    let ordered = query.order("created_at", { ascending: false }).order("id")
    if (limit) ordered = ordered.range(offset, offset + limit - 1)

    const { data, error } = await ordered

    if (error) throw error
    return data
  }

  async findOne(tenantId: string, id: string) {
    const { data, error } = await this.supabaseService.client
      .from("projects")
      .select(
        `
        *,
        tasks:tasks(*),
        team_members:project_members(
          user:profiles(id, full_name, email, avatar_url)
        )
      `,
      )
      .eq("tenant_id", tenantId)
      .eq("id", id)
      // A task row left pointing here from another tenant is not shown.
      .eq("tasks.tenant_id", tenantId)
      .single()

    // A missing row becomes 404 in the exception filter; a real failure stays one.
    if (error) throw error
    return data
  }

  async update(tenantId: string, id: string, updateProjectDto: UpdateProjectDto) {
    const { team_member_ids, ...projectColumns } = updateProjectDto
    await this.assertManager(tenantId, projectColumns.manager_id)

    // An update with no columns returns no row, so a team-only change reads it.
    const projects = this.supabaseService.client.from("projects")
    const query = Object.keys(projectColumns).length ? projects.update(projectColumns) : projects.select()
    const { data, error } = await query.eq("tenant_id", tenantId).eq("id", id).select().single()

    if (error) throw error

    await this.replaceTeam(tenantId, id, team_member_ids)

    return data
  }

  async remove(tenantId: string, id: string) {
    const { error } = await this.supabaseService.client.from("projects").delete().eq("tenant_id", tenantId).eq("id", id)

    if (error) throw error
    return { message: "Project deleted successfully" }
  }

  /**
   * Sets a project's team to exactly the given profiles, or leaves it alone when
   * the request said nothing about the team.
   *
   * Only profiles inside the tenant are accepted, so naming somebody else's user
   * id adds nobody rather than putting an outsider on the project. New people go
   * in before anyone is taken out, so a failure halfway never empties a team.
   */
  private async replaceTeam(tenantId: string, projectId: string, memberIds?: string[]): Promise<void> {
    // null passes @IsOptional, and means the same as leaving the field out.
    if (!memberIds) return

    const wanted = await this.profilesInTenant(tenantId, memberIds)
    const current = await this.teamOf(projectId)

    const toAdd = wanted.filter((id) => !current.includes(id))
    if (toAdd.length > 0) {
      const { error } = await this.supabaseService.client
        .from("project_members")
        .insert(toAdd.map((id) => ({ project_id: projectId, user_id: id })))

      if (error) throw error
    }

    const toRemove = current.filter((id) => !wanted.includes(id))
    if (toRemove.length === 0) return

    const { error } = await this.supabaseService.client
      .from("project_members")
      .delete()
      .eq("project_id", projectId)
      .in("user_id", toRemove)

    if (error) throw error
  }

  private async profilesInTenant(tenantId: string, ids: string[]): Promise<string[]> {
    if (ids.length === 0) return []

    const { data, error } = await this.supabaseService.client
      .from("profiles")
      .select("id")
      .eq("tenant_id", tenantId)
      .in("id", ids)

    if (error) throw error
    return (data ?? []).map((profile) => profile.id)
  }

  private async teamOf(projectId: string): Promise<string[]> {
    const { data, error } = await this.supabaseService.client
      .from("project_members")
      .select("user_id")
      .eq("project_id", projectId)

    if (error) throw error
    return (data ?? []).map((member) => member.user_id)
  }

  private assertManager(tenantId: string, managerId: string | undefined) {
    return assertInTenant(this.supabaseService.client, tenantId, "profiles", "manager_id", managerId)
  }

  async getProjectStats(tenantId: string, projectId: string) {
    // project_members has no tenant column, so the project is checked first.
    const { error } = await this.supabaseService.client
      .from("projects")
      .select("id")
      .eq("tenant_id", tenantId)
      .eq("id", projectId)
      .single()

    // A missing row becomes 404 in the exception filter; a real failure stays one.
    if (error) throw error

    const [tasks, completedTasks, teamMembers] = await Promise.all([
      this.supabaseService.client
        .from("tasks")
        .select("id", { count: "exact" })
        .eq("tenant_id", tenantId)
        .eq("project_id", projectId),
      this.supabaseService.client
        .from("tasks")
        .select("id", { count: "exact" })
        .eq("tenant_id", tenantId)
        .eq("project_id", projectId)
        .eq("status", "completed"),
      this.supabaseService.client.from("project_members").select("id", { count: "exact" }).eq("project_id", projectId),
    ])

    const failed = tasks.error ?? completedTasks.error ?? teamMembers.error
    if (failed) throw failed

    return {
      totalTasks: tasks.count || 0,
      completedTasks: completedTasks.count || 0,
      teamMembers: teamMembers.count || 0,
      completionRate: tasks.count ? Math.round(((completedTasks.count || 0) / tasks.count) * 100) : 0,
    }
  }
}
