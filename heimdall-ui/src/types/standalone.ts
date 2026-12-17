export interface LocalJvm {
  pid: string
  name: string
  current: string
}

export interface MonitoredSource {
  name: string
  connected: boolean
  pid?: number
  vmName?: string
  dashboardUrl?: string
  error?: string
}
