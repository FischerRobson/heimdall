export interface SqlStats {
  sql: string
  count: number
  timed: number
  avgMs: number
  maxMs: number
  totalMs: number
}

export interface DatabaseInfo {
  statementsPerSecond: number
  statementsLastMinute: number
  timed: boolean
  statisticsEnabled: boolean
  hibernate?: Record<string, number | string | null>
  slowest: SqlStats[]
  mostFrequent: SqlStats[]
  mostTime: SqlStats[]
}
