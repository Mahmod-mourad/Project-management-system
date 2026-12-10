import { CallHandler, ExecutionContext, Injectable, NestInterceptor } from "@nestjs/common"
import { map, Observable } from "rxjs"

import { CONTACT_ROLES } from "../decorators/roles.decorator"

/**
 * Blanks the email and phone of other people for a caller who may not see them,
 * wherever a profile sits in the answer: a user, an assignee, a team member.
 *
 * The fields stay, as an empty string and null, because installed apps and the
 * web read them. Must run after JwtAuthGuard, which puts the profile on the
 * request; without one, everything is hidden.
 */
@Injectable()
export class ContactPrivacyInterceptor implements NestInterceptor {
  intercept(context: ExecutionContext, next: CallHandler): Observable<unknown> {
    const { user } = context.switchToHttp().getRequest()
    if (CONTACT_ROLES.includes(user?.role)) return next.handle()

    return next.handle().pipe(map((body) => hideContacts(body, user?.id)))
  }
}

function hideContacts(value: unknown, viewerId: string | undefined): unknown {
  if (Array.isArray(value)) return value.map((item) => hideContacts(item, viewerId))
  if (value === null || typeof value !== "object" || value instanceof Date) return value

  const entries = Object.entries(value).map(([key, item]) => [key, hideContacts(item, viewerId)])
  const copy: Record<string, unknown> = Object.fromEntries(entries)

  if (copy.id !== viewerId) {
    if ("email" in copy) copy.email = ""
    if ("phone" in copy) copy.phone = null
  }

  return copy
}
