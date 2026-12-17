import { ContainerLimits, Metrics } from '../types/metrics'
import { Card } from './ui/Card'
import { StatGrid, StatTile } from './ui/StatTile'

interface Props {
  data: Metrics
}

function ratio(used: number | null | undefined, limit: number | null | undefined) {
  return used != null && limit ? used / limit : 0
}

function ContainerTile({ container }: { container: ContainerLimits | null | undefined }) {
  if (!container?.source) return <StatTile label="Container" value="–" sub="no cgroup limits" />
  const sub = [
    container.memoryUsedMb != null ? `${container.memoryUsedMb} MB used` : null,
    container.cpuLimit != null ? `${container.cpuLimit} cpu` : null,
  ].filter(Boolean).join(' · ')
  return (
    <StatTile
      label="Container"
      value={container.memoryLimitMb != null ? `${container.memoryLimitMb} MB` : 'no mem limit'}
      sub={sub}
      tone={ratio(container.memoryUsedMb, container.memoryLimitMb) > 0.9 ? 'warn' : 'default'}
    />
  )
}

export function NativeMemoryInfo({ data }: Props) {
  const pools = data.memoryPools
  const process = data.processInfo
  if (!pools || !process) return null

  return (
    <Card title="Off-heap & process" accent="teal">
      <StatGrid columns={3}>
        <StatTile label="Non-heap" value={`${pools.nonHeapUsedMb} MB`} sub={`${pools.nonHeapCommittedMb} MB committed`} />
        <StatTile label="Metaspace" value={`${pools.metaspaceUsedMb} MB`} sub={pools.metaspaceMaxMb != null ? `max ${pools.metaspaceMaxMb} MB` : 'no max'} />
        <StatTile label="Direct buffers" value={`${pools.directUsedMb} MB`} sub={`${pools.directCapacityMb} MB capacity`} />
        <StatTile label="Classes" value={process.classesLoaded} sub={`${process.classesUnloaded} unloaded`} />
        {process.openFileDescriptors != null && (
          <StatTile
            label="File descriptors"
            value={process.openFileDescriptors}
            sub={`of ${process.maxFileDescriptors}`}
            tone={ratio(process.openFileDescriptors, process.maxFileDescriptors) > 0.8 ? 'warn' : 'default'}
          />
        )}
        <ContainerTile container={data.containerLimits} />
      </StatGrid>
    </Card>
  )
}
