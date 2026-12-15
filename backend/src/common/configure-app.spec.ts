import { swaggerEnabled } from "./configure-app"

describe("swaggerEnabled", () => {
  it.each([
    [{ NODE_ENV: "development" }, true],
    [{}, true],
    [{ NODE_ENV: "production" }, false],
    [{ NODE_ENV: "production", ENABLE_SWAGGER: "false" }, false],
    [{ NODE_ENV: "production", ENABLE_SWAGGER: "true" }, true],
    [{ NODE_ENV: "development", ENABLE_SWAGGER: "false" }, false],
  ])("%j -> %s", (env, expected) => {
    expect(swaggerEnabled(env as NodeJS.ProcessEnv)).toBe(expected)
  })
})
