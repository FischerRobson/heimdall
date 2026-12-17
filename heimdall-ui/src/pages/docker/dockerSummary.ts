import { DockerContainer } from '../../types/docker'

export function clusterOf(container: DockerContainer): string {
  return container.cluster ?? 'unknown'
}

export function groupByCluster(containers: DockerContainer[]): Map<string, DockerContainer[]> {
  const groups = new Map<string, DockerContainer[]>()
  for (const container of containers) {
    const cluster = clusterOf(container)
    groups.set(cluster, [...groups.get(cluster) ?? [], container])
  }
  return groups
}

export function summarize(containers: DockerContainer[], hostMemory: number | null) {
  return {
    cpu: Math.round(containers.reduce((sum, container) => sum + container.stats.cpuPercent, 0) * 10) / 10,
    memory: containers.reduce((sum, container) => sum + container.stats.memoryUsed, 0),
    memoryLimit: hostMemory ?? Math.max(0, ...containers.map(container => container.stats.memoryLimit)),
  }
}
