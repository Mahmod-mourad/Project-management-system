import { Logger } from "@nestjs/common"
import { NestFactory } from "@nestjs/core"
import type { NestExpressApplication } from "@nestjs/platform-express"
import { AppModule } from "./app.module"
import { configureApp, swaggerEnabled } from "./common/configure-app"
import { trustProxyHops } from "./common/trust-proxy"

async function bootstrap() {
  const logger = new Logger("Bootstrap")
  const app = await NestFactory.create<NestExpressApplication>(AppModule, {
    cors: {
      origin: process.env.FRONTEND_URL || "http://localhost:3000",
      credentials: true,
    },
  })

  app.set("trust proxy", trustProxyHops(process.env.TRUST_PROXY_HOPS))
  configureApp(app)

  const port = process.env.PORT || 3001
  await app.listen(port)

  logger.log(`Project Management API running on port ${port}`)
  if (swaggerEnabled()) logger.log(`API documentation: http://localhost:${port}/api/docs`)
}

bootstrap()
