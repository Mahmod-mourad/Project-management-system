/**
 * "Contains" pattern for ilike. What the person typed is matched as typed:
 * `%` and `_` are escaped, and `*`, which PostgREST reads as `%` and offers no
 * escape for, becomes "any one character".
 */
export function containsPattern(text: string): string {
  const literal = text.replace(/[\\%_]/g, "\\$&").replace(/\*/g, "_")
  return `%${literal}%`
}
