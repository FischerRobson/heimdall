export interface FlameNode {
  name: string
  value: number
  children: FlameNode[]
}

export interface PinnedEvent {
  timestamp: number
  durationMs: number
  thread: string
  stackTrace: string[]
}

export interface ProfilingStatus {
  sampling: { available: boolean, sampling: boolean, startedAt: number, samples: number, pinnedEvents: number }
  recording: { state: string, startedAt: string | null, durationSeconds: number | null }
}
