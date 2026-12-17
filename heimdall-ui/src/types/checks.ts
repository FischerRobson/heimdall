export interface HealthCheckState {
  name: string
  /** liveness, readiness, startup or wellness */
  kinds: string[]
  status: 'UP' | 'DOWN' | string
  data: Record<string, unknown>
  /** when it last changed status */
  since: number
}

export interface HealthChange {
  timestamp: number
  check: string
  from: string | null
  to: string
}

export interface ChecksInfo {
  status: string
  readAt: number
  checks: HealthCheckState[]
  history: HealthChange[]
}
