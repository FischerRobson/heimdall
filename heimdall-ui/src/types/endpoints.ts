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
