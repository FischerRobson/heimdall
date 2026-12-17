import { useAction } from '../hooks/useAction'
import { useFeature } from '../hooks/useFeatures'
import { GcResult, MemoryInfo as MemoryInfoType } from '../types/metrics'
import { apiUrl, postJson } from '../utils/api'
import { Button, ButtonLink } from './ui/Button'
import { Card } from './ui/Card'
import { UsageBar } from './ui/ProgressBar'
import { StatGrid, StatTile } from './ui/StatTile'

interface Props {
  data: MemoryInfoType
}

export function MemoryInfo({ data }: Props) {
  const admin = useFeature('admin')
  const heapDumpOn = useFeature('heap-dump')
  const gc = useAction(() => postJson<GcResult>('api/metrics/gc'))

  const actions = (
    <>
      {heapDumpOn && (
        <ButtonLink
          variant="warning"
          size="sm"
          href={apiUrl('api/metrics/heapdump?live=true')}
          title="Downloads a .hprof heap dump (live objects). Pauses the JVM while it is written and can be as large as the heap."
        >
          heap dump
        </ButtonLink>
      )}
      {admin && (
        <Button size="sm" onClick={() => gc.run()} disabled={gc.running}>
          {gc.running ? 'running…' : 'run gc'}
        </Button>
      )}
    </>
  )

  return (
    <Card title="Heap Memory" accent="green" actions={actions}>
      {gc.result && !gc.running && (
        <div className="mb-3 font-mono text-xs text-gray-500">
          freed {Math.max(gc.result.freedMb, 0).toFixed(1)} MB in {gc.result.durationMs}ms
        </div>
      )}
      <StatGrid className="mb-4">
        <StatTile label="In Usage" value={data.inUsage} unit="MB" />
        <StatTile label="Max Allowed" value={data.maxAllowed} unit="MB" />
        <StatTile label="Committed" value={data.committed} unit="MB" />
        <StatTile label="Initial" value={data.initialMemory} unit="MB" />
      </StatGrid>
      <UsageBar label="Usage" percent={data.percentage} />
    </Card>
  )
}
