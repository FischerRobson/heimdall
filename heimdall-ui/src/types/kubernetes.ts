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
