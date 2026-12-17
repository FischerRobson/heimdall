export interface DockerStats {
  cpuPercent: number
  memoryUsed: number
  memoryLimit: number
  memoryPercent: number
  networkIn: number
  networkOut: number
  blockRead: number
  blockWrite: number
}

export interface DockerContainer {
  shortId: string
  name: string
  image: string
  status: string
  state: string
  role: string
  cluster: string
  stats: DockerStats
}

export interface DockerHost {
  totalMemory?: number
}
