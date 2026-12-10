import { BadRequestException, ConflictException, Injectable } from "@nestjs/common"

import { SupabaseService } from "../supabase/supabase.service"
import { AuthService } from "./auth.service"
import { ChangePasswordDto } from "./dto/auth.dto"

/** What a signed-in user may do to their own account. */
@Injectable()
export class AccountService {
  constructor(
    private supabaseService: SupabaseService,
    private authService: AuthService,
  ) {}

  async changePassword(userId: string, { current_password, new_password }: ChangePasswordDto) {
    await this.confirmPassword(userId, current_password)

    const { error } = await this.supabaseService.client.auth.admin.updateUserById(userId, { password: new_password })
    if (error) throw new BadRequestException("That password was not accepted")

    // Whoever else holds a token is signed out; the caller carries on with this one.
    return { message: "Password changed", access_token: await this.authService.revokeSessions(userId) }
  }

  /**
   * One call removes both: the profile goes with the sign-in (ON DELETE CASCADE),
   * so a failure leaves the account whole and it can be tried again.
   */
  async deleteAccount(userId: string, password: string) {
    await this.confirmPassword(userId, password)
    await this.assertMayLeave(userId)

    const { error } = await this.supabaseService.client.auth.admin.deleteUser(userId)
    if (error) {
      // The database also refuses to lose the last administrator, when two leave
      // at once. The sign-in service hides why, so ask again for a clear answer.
      await this.assertMayLeave(userId)
      throw error
    }

    return { message: "Account deleted" }
  }

  /**
   * A signed-in token alone is not enough for either action: it may be on a
   * phone somebody else picked up. A wrong password is a 400, because clients
   * sign the user out on 401.
   */
  private async confirmPassword(userId: string, password: string) {
    // The sign-in address lives in the auth service; the profile's copy can differ.
    const { data, error } = await this.supabaseService.client.auth.admin.getUserById(userId)
    if (error || !data.user?.email) throw error ?? new BadRequestException("Account has no sign-in address")

    // A throwaway client, for the reason given on createAuthClient.
    const { error: wrong } = await this.supabaseService
      .createAuthClient()
      .auth.signInWithPassword({ email: data.user.email, password })
    if (wrong) throw new BadRequestException("The current password is not correct")
  }

  /** The database enforces the administrator rule; this gives it a clear answer. */
  private async assertMayLeave(userId: string) {
    const { client } = this.supabaseService
    const { data: profile, error } = await client
      .from("profiles")
      .select("tenant_id, role, is_platform_admin")
      .eq("id", userId)
      .single()
    if (error) throw error
    // Only the database can make another one, so losing the last locks everyone out.
    if (profile.is_platform_admin) throw new ConflictException("A platform administrator cannot delete their account")
    if (profile.role !== "admin") return

    const { data: admins, error: listError } = await client
      .from("profiles")
      .select("id")
      .eq("tenant_id", profile.tenant_id)
      .eq("role", "admin")
    if (listError) throw listError

    if (admins.length <= 1) {
      throw new ConflictException("You are the only administrator. Make someone else an administrator first.")
    }
  }
}
