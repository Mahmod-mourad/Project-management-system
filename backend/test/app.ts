import { INestApplication, ValidationPipe } from "@nestjs/common"
import { Test } from "@nestjs/testing"

import { AppModule } from "../src/app.module"
import { SupabaseService } from "../src/supabase/supabase.service"
import { FakeSupabase } from "./fake-supabase"

export const id = (n: number) => `00000000-0000-4000-a000-${String(n).padStart(12, "0")}`

/** The real application over the in-memory database. */
export async function startApp(db: FakeSupabase): Promise<INestApplication> {
  process.env.SUPABASE_URL ??= "https://placeholder.supabase.co"
  process.env.SUPABASE_SERVICE_ROLE_KEY ??= "placeholder-service-role-key"
  process.env.JWT_SECRET ??= "test-secret"

  const moduleRef = await Test.createTestingModule({ imports: [AppModule] })
    .overrideProvider(SupabaseService)
    .useValue(db)
    .compile()

  const app = moduleRef.createNestApplication()
  app.setGlobalPrefix("api/v1")
  app.useGlobalPipes(new ValidationPipe({ whitelist: true, forbidNonWhitelisted: true, transform: true }))
  // Bound to the address supertest calls: a port free on every address can still
  // be another program's on 127.0.0.1, which then answers instead.
  await app.listen(0, "127.0.0.1")
  return app
}
