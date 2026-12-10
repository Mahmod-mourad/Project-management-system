import { Controller, Get } from "@nestjs/common"
import { ApiOperation, ApiTags } from "@nestjs/swagger"

/**
 * What an installed app needs to know before anyone signs in.
 *
 * Raising ANDROID_MIN_VERSION_CODE makes older installs ask the user to update.
 * Anything unreadable means 1, so a typo cannot lock every user out.
 */
@ApiTags("app-config")
@Controller("app-config")
export class AppConfigController {
  @Get()
  @ApiOperation({ summary: "Settings for installed apps" })
  get() {
    const minimum = Number(process.env.ANDROID_MIN_VERSION_CODE)
    return { android: { minSupportedVersionCode: Number.isInteger(minimum) && minimum > 0 ? minimum : 1 } }
  }
}
