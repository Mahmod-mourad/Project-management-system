import { ForbiddenException, Injectable, UnauthorizedException } from "@nestjs/common"
import { JwtService } from "@nestjs/jwt"
import { SupabaseService } from "../supabase/supabase.service"
import { LoginDto } from "./dto/auth.dto"

/** The columns of a profile row that signing a token needs. */
export interface SessionProfile {
  id: string
  tenant_id: string
  email?: string
  token_version?: number
  is_platform_admin?: boolean
}

@Injectable()
export class AuthService {
  constructor(
    private jwtService: JwtService,
    private supabaseService: SupabaseService,
  ) {}


  async login(loginDto: LoginDto) {
    const { email, password } = loginDto

    // Deliberately not the shared client: signInWithPassword would leave the
    // caller's session on it, and every query the API made afterwards would go
    // out as that user rather than as the service role.
    const { data: authData, error: authError } = await this.supabaseService
      .createAuthClient()
      .auth.signInWithPassword({ email, password })

    if (authError) {
      throw new UnauthorizedException("Invalid credentials")
    }

    // Get user profile
    const { data: profile, error: profileError } = await this.supabaseService.client
      .from("profiles")
      .select("*")
      .eq("id", authData.user.id)
      .single()

    if (profileError) {
      throw new UnauthorizedException("User profile not found")
    }

    await this.assertTenantActive(profile)

    return {
      access_token: this.sign({ ...profile, id: authData.user.id, email: authData.user.email }),
      user: {
        id: authData.user.id,
        email: authData.user.email,
        full_name: profile.full_name,
        tenant_id: profile.tenant_id,
        // The UI hides administrator-only actions on these two. Sending them
        // saves the client a second round trip just to draw its own menu; the
        // API still checks both itself on every request.
        role: profile.role,
        is_platform_admin: profile.is_platform_admin ?? false,
      },
    }
  }

  async validateUser(userId: string) {
    const { data: profile, error } = await this.supabaseService.client
      .from("profiles")
      .select("*")
      .eq("id", userId)
      .single()

    // Only "no such row" says the account is gone. A database that cannot answer
    // is a 500, so that nobody is signed out because of it.
    if (error && error.code !== "PGRST116") throw error
    if (!profile) throw new UnauthorizedException("User not found")

    return profile
  }

  /** The profile behind a verified token, unless its sessions were ended since it was issued. */
  async authenticate(payload: { sub: string; ver?: number }) {
    const profile = await this.validateUser(payload.sub)

    // Tokens and rows from before sessions could be ended both count as 0.
    if ((payload.ver ?? 0) !== (profile.token_version ?? 0)) {
      throw new UnauthorizedException("This session has ended")
    }

    return profile
  }

  /** Ends every session of the user, and returns a token for one that starts now. */
  async revokeSessions(userId: string): Promise<string> {
    const profile = await this.validateUser(userId)
    const token_version = (profile.token_version ?? 0) + 1

    const { error } = await this.supabaseService.client.from("profiles").update({ token_version }).eq("id", userId)
    if (error) throw error

    return this.sign({ ...profile, token_version })
  }

  /**
   * Takes the profile the guard checked, not a fresh read: a sign-out arriving in
   * between then leaves the new token as dead as the old one.
   */
  async refreshToken(profile: SessionProfile) {
    await this.assertTenantActive(profile)

    return { access_token: this.sign(profile) }
  }

  private sign(profile: SessionProfile): string {
    const { id: sub, email, tenant_id, token_version } = profile

    return this.jwtService.sign({ sub, email, tenant_id, ver: token_version ?? 0 })
  }

  /**
   * Without this, sign-in succeeded for a suspended tenant and every request
   * after it was refused, so the user bounced back to the sign-in screen with no
   * explanation. A platform administrator is let in, because reactivating the
   * tenant may be what they came to do.
   */
  private async assertTenantActive(profile: { tenant_id: string; is_platform_admin?: boolean }) {
    if (profile.is_platform_admin) return

    const { data: tenant, error } = await this.supabaseService.client
      .from("tenants")
      .select("status")
      .eq("id", profile.tenant_id)
      .single()

    if (error) throw error
    if (tenant.status !== "active") {
      throw new ForbiddenException(`Your organisation's account is ${tenant.status}. Contact your administrator.`)
    }
  }

  /** Signs the user out everywhere: sessions are not tracked one by one. */
  async logout(userId: string) {
    await this.revokeSessions(userId)

    return { message: "Logged out successfully" }
  }
}
