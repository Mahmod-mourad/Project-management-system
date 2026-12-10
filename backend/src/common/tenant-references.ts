import { BadRequestException } from "@nestjs/common"
import type { SupabaseClient } from "@supabase/supabase-js"

/**
 * Refuses an id in a request body that does not belong to the caller's tenant.
 *
 * Foreign keys only prove the row exists somewhere. Without this, a task could
 * point at another tenant's project or user, and the joins on the way back out
 * would show that tenant's data. Undefined and null mean "not set".
 */
export async function assertInTenant(
  client: SupabaseClient,
  tenantId: string,
  table: "projects" | "profiles",
  field: string,
  id: string | null | undefined,
): Promise<void> {
  if (!id) return

  const { data, error } = await client.from(table).select("id").eq("tenant_id", tenantId).eq("id", id).maybeSingle()

  if (error) throw error
  if (!data) throw new BadRequestException(`${field} does not match anything in your organisation`)
}
