import type { SupabaseClient } from "@supabase/supabase-js"

type Row = { id?: string }

/**
 * Inserts a row, treating a repeat of the same client-named id as "make it look
 * like this": a phone retries when it never heard the answer, and may have been
 * edited in between. An id that is taken by another tenant stays a conflict.
 */
export async function insertOrRepeat(client: SupabaseClient, table: string, tenantId: string, row: Row) {
  const inserted = await client
    .from(table)
    .insert({ ...row, tenant_id: tenantId })
    .select()
    .single()

  if (!inserted.error) return inserted.data
  if (!row.id || inserted.error.code !== "23505") throw inserted.error

  const repeated = await client.from(table).update(row).eq("tenant_id", tenantId).eq("id", row.id).select().single()

  // No row of ours has that id, so the conflict is the honest answer.
  if (repeated.error?.code === "PGRST116") throw inserted.error
  if (repeated.error) throw repeated.error
  return repeated.data
}
