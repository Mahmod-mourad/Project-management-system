// supabase-js calls <url>/rest/v1/<table>; a bare PostgREST serves <table> at
// the root. This forwards /rest/v1/* to it, which is all the Supabase gateway
// does for these tests. CI only.
import http from "node:http"

const target = new URL(process.env.POSTGREST_URL ?? "http://127.0.0.1:3000")
const port = Number(process.env.GATEWAY_PORT ?? 54321)

http
  .createServer((req, res) => {
    const path = req.url.replace(/^\/rest\/v1/, "") || "/"
    const upstream = http.request(
      { host: target.hostname, port: target.port, path, method: req.method, headers: { ...req.headers, host: target.host } },
      (response) => {
        res.writeHead(response.statusCode, response.headers)
        response.pipe(res)
      },
    )
    upstream.on("error", (error) => {
      res.writeHead(502)
      res.end(String(error))
    })
    req.pipe(upstream)
  })
  .listen(port, "127.0.0.1", () => console.log(`gateway on ${port} -> ${target.origin}`))
