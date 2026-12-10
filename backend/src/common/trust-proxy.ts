/**
 * How many reverse proxies sit in front of the API.
 *
 * Behind one, every request seems to come from the proxy's address, so the
 * sign-in limit would be shared by everybody. With none, trusting the
 * X-Forwarded-For header would let a caller pick their own address. So it is
 * off unless the deployment says otherwise.
 */
export function trustProxyHops(value: string | undefined): number {
  const hops = Number(value)
  return Number.isInteger(hops) && hops > 0 ? hops : 0
}
