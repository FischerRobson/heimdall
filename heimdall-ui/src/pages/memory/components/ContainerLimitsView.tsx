import { EmptyState } from '../../../components/PageState'
import { StatGrid, StatTile } from '../../../components/ui/StatTile'
import { Footnote } from '../../../components/ui/Text'
import { ContainerLimits } from '../../../types/metrics'

interface Props {
  limits: ContainerLimits | null | undefined
  processors: number
}

export function ContainerLimitsView({ limits, processors }: Props) {
  if (!limits?.source) return <EmptyState text="no cgroup limits" hint="not in a container, or the container has no memory/cpu limit" />
  return (
    <>
      <StatGrid>
        <StatTile
          label="memory limit"
          value={limits.memoryLimitMb != null ? `${limits.memoryLimitMb} MB` : 'none'}
          sub={limits.memoryUsedMb != null && `${limits.memoryUsedMb} MB used (incl. page cache)`}
        />
        <StatTile label="cpu limit" value={limits.cpuLimit != null ? `${limits.cpuLimit} cores` : 'none'} sub={`JVM sees ${processors} processors`} />
      </StatGrid>
      <Footnote>from {limits.source}</Footnote>
    </>
  )
}
