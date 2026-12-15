import { INestApplication, ValidationPipe } from "@nestjs/common"
import { DocumentBuilder, SwaggerModule } from "@nestjs/swagger"
import helmet from "helmet"

export const API_TITLE = "Project Management API"

/**
 * The API documentation lists every route and DTO, so it is off in production
 * unless ENABLE_SWAGGER=true says otherwise (and can be switched off elsewhere
 * with ENABLE_SWAGGER=false).
 */
export function swaggerEnabled(env: NodeJS.ProcessEnv = process.env): boolean {
  if (env.ENABLE_SWAGGER === "true") return true
  if (env.ENABLE_SWAGGER === "false") return false
  return env.NODE_ENV !== "production"
}

/**
 * Everything both entry points (src/main.ts and the Vercel handler in
 * api/index.js) and the HTTP tests need to share, so they cannot drift apart.
 */
export function configureApp(app: INestApplication): void {
  app.use(helmet())
  app.setGlobalPrefix("api/v1")
  app.useGlobalPipes(new ValidationPipe({ whitelist: true, forbidNonWhitelisted: true, transform: true }))

  if (swaggerEnabled()) {
    const config = new DocumentBuilder()
      .setTitle(API_TITLE)
      .setDescription("Multi-tenant project management API")
      .setVersion("1.0")
      .addBearerAuth()
      .build()
    SwaggerModule.setup("api/docs", app, SwaggerModule.createDocument(app, config))
  }
}
