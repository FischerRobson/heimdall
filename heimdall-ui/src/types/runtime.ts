export interface LogEntry {
  seq: number
  timestamp: number
  level: string
  logger: string
  thread: string
  message: string
  stackTrace: string | null
}

export interface LoggerView {
  name: string
  level: string | null
  effectiveLevel: string
  changed: boolean
}

export interface ConfigProperty {
  name: string
  value: string
  source: string
  ordinal: number
  masked: boolean
}

export interface Extension {
  artifact: string
  name: string | null
}

export interface ScheduledJob {
  id: string
  method: string | null
  previousFireTime: string | null
  nextFireTime: string | null
  overdue: boolean
  paused: boolean
}

export interface CacheView {
  name: string
  size: number | null
}

export interface CacheList {
  canInvalidate: boolean
  caches: CacheView[]
}

export interface SchedulerState {
  running: boolean
  canControl: boolean
  jobs: ScheduledJob[]
}

export interface RuntimeConfig {
  properties: ConfigProperty[]
  extensions: Extension[]
}

export interface AuditEntry {
  timestamp: number
  actor: string
  address: string | null
  role: string
  method: string
  path: string
  status: number
}

export interface LoggerList {
  canChange: boolean
  loggers: LoggerView[]
}
