export interface ErrorGroup {
  id: string
  /** error, or warning (likely a problem without failing, e.g. an N+1 query) */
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
