import { SetMetadata } from "@nestjs/common"

export const ROLES_KEY = "roles"

/** Who may manage projects and delete tasks. The web mirrors this in lib/permissions.ts. */
export const MANAGEMENT_ROLES = ["admin", "manager"] as const

/** Who sees the email and phone of colleagues. Everyone sees their own. */
export const CONTACT_ROLES: readonly string[] = MANAGEMENT_ROLES

/**
 * Restricts a handler to the listed tenant roles.
 *
 * Only meaningful alongside RolesGuard, which reads this metadata. The role
 * comes from the authenticated profile, so it cannot be set by the caller.
 */
export const Roles = (...roles: string[]) => SetMetadata(ROLES_KEY, roles)
