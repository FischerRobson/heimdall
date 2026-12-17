export interface ErrorGroup {
  id: string
  kind?: 'error' | 'warning'
  type: string
  location: string
  message: string | null
  count: number
  lastMinute: number
  firstSeen: number
  lastSeen: number
  sources: ('trace' | 'method' | 'log')[]
  traceIds: string[]
  stack: string[]
}

export interface HeimdallEvent {
  seq: number
  timestamp: number
  type: 'startup' | 'gc' | 'log-level' | 'scheduler' | 'cache' | 'error' | string
  message: string
}
