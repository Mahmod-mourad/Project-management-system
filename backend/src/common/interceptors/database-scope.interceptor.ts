import { CallHandler, ExecutionContext, Injectable, NestInterceptor } from "@nestjs/common"
import { Observable } from "rxjs"
import { SupabaseService } from "../../supabase/supabase.service"

/**
 * Runs the route handler inside the database scope TenantGuard made for the
 * request, so everything the handler awaits sees the caller's tenant-scoped
 * client through SupabaseService.client. A guard cannot do this itself: what it
 * sets does not carry over into the handler's async context.
 *
 * Requests without a scope (public routes, platform routes) run as they are.
 */
@Injectable()
export class DatabaseScopeInterceptor implements NestInterceptor {
  constructor(private readonly supabase: SupabaseService) {}

  intercept(context: ExecutionContext, next: CallHandler): Observable<unknown> {
    const scope = context.switchToHttp().getRequest().databaseScope
    // next.handle() starts the handler when it is subscribed to, so subscribe inside the scope.
    return new Observable((subscriber) => this.supabase.runInScope(scope, () => next.handle().subscribe(subscriber)))
  }
}
