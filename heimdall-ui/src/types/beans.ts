export type BeanHealth = 'ok' | 'slow' | 'error'

export interface BeanNode {
  id: string
  name: string
  fullClass: string
  scope: string
  types: string[]
}

export interface BeanEdge {
  from: string
  to: string
}

export interface BeanGraphData {
  nodes: BeanNode[]
  edges: BeanEdge[]
}

export interface MethodStats {
  method: string
  calls: number
  errors: number
  avgMs: number
  p95Ms: number
  recentErrorRatePct: number
  minMs: number
  maxMs: number
  lastCalledAt: number
  lastError: string | null
  health: BeanHealth
}

export interface BeanStats {
  id: string
  name: string
  calls: number
  errors: number
  avgMs: number
  maxMs: number
  health: BeanHealth
  methods: MethodStats[]
}

export interface BeanStatsResponse {
  slowThresholdMs: number
  beans: BeanStats[]
}
