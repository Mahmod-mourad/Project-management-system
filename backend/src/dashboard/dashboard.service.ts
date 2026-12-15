import { Injectable } from "@nestjs/common"
import { SupabaseService } from "../supabase/supabase.service"

/** A task that is neither of these is still open. */
const CLOSED = ["completed", "cancelled"]

/**
 * Counted by the database, so the numbers are right past the 1000-row cap on a
 * response, and "overdue" is decided by the server's date (UTC), not a phone's.
 */
@Injectable()
export class DashboardService {
  constructor(private supabaseService: SupabaseService) {}

  async summary(tenantId: string, userId: string) {
    const today = new Date().toISOString().slice(0, 10)
    const [projects, inProgress, completedProjects, tasks, completed, open, overdue, myOpen, myOverdue] =
      await Promise.all([
        this.count(this.rows("projects", tenantId)),
        this.count(this.rows("projects", tenantId).eq("status", "in_progress")),
        this.count(this.rows("projects", tenantId).eq("status", "completed")),
        this.count(this.rows("tasks", tenantId)),
        this.count(this.rows("tasks", tenantId).eq("status", "completed")),
        this.count(this.openTasks(tenantId)),
        this.count(this.openTasks(tenantId).lt("due_date", today)),
        this.count(this.openTasks(tenantId).eq("assignee_id", userId)),
        this.count(this.openTasks(tenantId).eq("assignee_id", userId).lt("due_date", today)),
      ])

    return {
      projects: { total: projects, inProgress, completed: completedProjects },
      tasks: { total: tasks, open, completed, overdue },
      myTasks: { open: myOpen, overdue: myOverdue },
    }
  }

  private rows(table: "projects" | "tasks", tenantId: string) {
    return this.supabaseService.client
      .from(table)
      .select("id", { count: "exact", head: true })
      .eq("tenant_id", tenantId)
  }

  private openTasks(tenantId: string) {
    return this.rows("tasks", tenantId).neq("status", CLOSED[0]).neq("status", CLOSED[1])
  }

  private async count(query: PromiseLike<{ count: number | null; error: unknown }>): Promise<number> {
    const { count, error } = await query
    if (error) throw error
    return count ?? 0
  }
}
