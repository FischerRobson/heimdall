export interface InstanceSummary {
  name: string
  url: string
  source: string
  labels: Record<string, string>
  status: string
  error: string | null
  checkedAt: number | null
  heapPct: number | null
  cpuPct: number | null
  threads: number | null
  uptime: string | null
  version: string | null
  requestsPerSecond: number | null
  worstP95Ms: number | null
  worstEndpoint: string | null
  errorRatePct: number | null
  firingAlerts: number | null
}

export interface HubInfo {
  enabled: boolean
  instances: InstanceSummary[]
}
