export interface InstanceSummary {
  name: string
  url: string
  /** config or kubernetes */
  source: string
  labels: Record<string, string>
  /** up, unauthorized or down */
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

export interface PodContainer {
  name: string
  image: string
  ready: boolean
  restarts: number
  state: string
  lastTermination: string | null
  requests: Record<string, string>
  limits: Record<string, string>
  probes: Record<string, string>
}

export interface PodEvent {
  type: string
  reason: string
  message: string
  count: number | null
  lastSeen: string | null
}

export interface Pod {
  name: string
  namespace: string
  phase: string
  node: string | null
  podIp: string | null
  startTime: string | null
  self: boolean
  restarts: number
  labels: Record<string, string>
  containers: PodContainer[]
  events: PodEvent[]
}

export interface PodsInfo {
  available: boolean
  error?: string
  selector: string | null
  namespace?: string
  pods?: Pod[]
}

/** The instance's own dashboard. */
export function dashboardUrl(instance: { url: string }): string {
  return `${instance.url.replace(/\/+$/, '')}/heimdall/`
}

/** Which cell of a column is the worst (highest), to highlight it; null when fewer than two values. */
export function worstIndex(values: (number | null)[]): number | null {
  let worst: number | null = null
  let count = 0
  values.forEach((v, i) => {
    if (v == null) return
    count++
    if (worst == null || v > (values[worst] as number)) worst = i
  })
  return count >= 2 ? worst : null
}
