export type MeterType = 'gauge' | 'counter' | 'timer' | 'long-task-timer' | 'summary' | string

export interface MeterInfo {
  name: string
  type: MeterType
  unit: string | null
  description: string | null
  tags: Record<string, string>
}

export interface MeterValue {
  name: string
  type: MeterType
  unit: string | null
  tags: Record<string, string>
  values: Record<string, number | null>
}

export interface MeterList {
  available: boolean
  meters: MeterInfo[]
}
