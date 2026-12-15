import { Body, Controller, Post, UseGuards, Get, Request } from "@nestjs/common"
import { Throttle } from "@nestjs/throttler"
import { ApiTags, ApiOperation, ApiBearerAuth } from "@nestjs/swagger"
import { AccountService } from "./account.service"
import { AuthService, type SessionProfile } from "./auth.service"
import { ChangePasswordDto, DeleteAccountDto, LoginDto } from "./dto/auth.dto"
import { JwtAuthGuard } from "./guards/jwt-auth.guard"
import { LoginRateLimitGuard } from "./guards/login-rate-limit.guard"

interface AuthenticatedRequest {
  user: SessionProfile
}

/**
 * Sign in, sign out, and who am I.
 *
 * Registration is not here any more. POST /auth/register was public and took
 * the tenant to join from the request body, so anyone holding a tenant id could
 * put an account inside that tenant and read its data. Creating users is now
 * POST /users, which an administrator of the tenant makes.
 */
@ApiTags("auth")
@Controller("auth")
export class AuthController {
  constructor(
    private readonly authService: AuthService,
    private readonly accountService: AccountService,
  ) {}

  // 20 a minute per client on top of the per-account and per-address counts below.
  @Throttle({ default: { limit: 20, ttl: 60_000 } })
  @Post("login")
  @UseGuards(LoginRateLimitGuard)
  @ApiOperation({ summary: "Login user" })
  login(@Body() loginDto: LoginDto) {
    return this.authService.login(loginDto)
  }

  @Throttle({ default: { limit: 20, ttl: 60_000 } })
  @Post('refresh')
  @UseGuards(JwtAuthGuard)
  @ApiBearerAuth()
  @ApiOperation({ summary: 'Refresh access token' })
  refresh(@Request() req: AuthenticatedRequest) {
    return this.authService.refreshToken(req.user);
  }

  @Post('logout')
  @UseGuards(JwtAuthGuard)
  @ApiBearerAuth()
  @ApiOperation({ summary: 'Logout user' })
  logout(@Request() req: AuthenticatedRequest) {
    return this.authService.logout(req.user.id);
  }

  @Post("change-password")
  @UseGuards(JwtAuthGuard, LoginRateLimitGuard)
  @ApiBearerAuth()
  @ApiOperation({ summary: "Change your own password" })
  changePassword(@Request() req: AuthenticatedRequest, @Body() dto: ChangePasswordDto) {
    return this.accountService.changePassword(req.user.id, dto)
  }

  @Post("delete-account")
  @UseGuards(JwtAuthGuard, LoginRateLimitGuard)
  @ApiBearerAuth()
  @ApiOperation({ summary: "Delete your own account" })
  deleteAccount(@Request() req: AuthenticatedRequest, @Body() dto: DeleteAccountDto) {
    return this.accountService.deleteAccount(req.user.id, dto.password)
  }

  @Get('profile')
  @UseGuards(JwtAuthGuard)
  @ApiBearerAuth()
  @ApiOperation({ summary: 'Get current user profile' })
  getProfile(@Request() req: AuthenticatedRequest) {
    return req.user;
  }
}
