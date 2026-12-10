import type { TenantRole } from "./types"

/**
 * What to show, not what is allowed: the API checks every request itself.
 * Mirrors MANAGEMENT_ROLES in backend/src/common/decorators/roles.decorator.ts.
 */
const isManagement = (role: TenantRole | undefined) => role === "admin" || role === "manager"

export const canManageProjects = isManagement
export const canDeleteTasks = isManagement
