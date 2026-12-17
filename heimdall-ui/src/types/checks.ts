export interface HealthCheckState {
  name: string
  kinds: string[]
  status: 'UP' | 'DOWN' | string
  data: Record<string, unknown>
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
