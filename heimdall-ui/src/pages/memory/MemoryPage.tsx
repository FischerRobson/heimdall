import { EmptyState, LoadingState } from '../../components/PageState'
import { Card } from '../../components/ui/Card'
import { Footnote } from '../../components/ui/Text'
import { Metrics } from '../../types/metrics'
import { BufferPoolsTable } from './components/BufferPoolsTable'
import { ContainerLimitsView } from './components/ContainerLimitsView'
import { GcTimeline } from './components/GcTimeline'
import { MemoryPoolsTable } from './components/MemoryPoolsTable'
import { useGcEvents } from './useGcEvents'

interface Props {
  metrics: Metrics | null
}

export function MemoryPage({ metrics }: Props) {
  const events = useGcEvents()

  if (!metrics) return <LoadingState text="waiting for the first metrics…" />
  const pools = metrics.memoryPools
  if (!pools) return <EmptyState text="this backend doesn't report memory pools" />

  return (
    <div className="grid grid-cols-2 gap-4">
      <Card title="Memory pools (MB)" className="col-span-2">
        <MemoryPoolsTable pools={pools.pools} />
      </Card>
      <Card title="Buffers (NIO)">
        <BufferPoolsTable buffers={pools.buffers} />
        <Footnote>direct buffers live outside the heap — Netty and Vert.x use them for I/O</Footnote>
      </Card>
      <Card title="Container limits">
        <ContainerLimitsView limits={metrics.containerLimits} processors={metrics.cpuInfo.availableProcessors} />
      </Card>
      <Card title="Garbage collections" className="col-span-2">
        {events === null ? <LoadingState /> : <GcTimeline events={events} />}
      </Card>
    </div>
  )
}
