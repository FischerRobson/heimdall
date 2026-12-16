// GET /heimdall/api/endpoints/stats — times in ms; requestsPerSecond and errorRatePct
// (5xx, 0–100) over the last minute, everything else since startup or the last reset
export interface EndpointStats {
  httpMethod: string
  route: string
  calls: number
  clientErrors: number
  serverErrors: number
  avgMs: number
  p50Ms: number
  p95Ms: number
  p99Ms: number
  maxMs: number
  requestsPerSecond: number
  errorRatePct: number
  lastCalledAt: number
}
