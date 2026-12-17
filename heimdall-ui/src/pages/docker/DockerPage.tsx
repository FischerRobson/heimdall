import { EmptyState, ErrorState, LoadingState } from '../../components/PageState'
import { PageHeader } from '../../components/ui/Page'
import { StatGrid } from '../../components/ui/StatTile'
import { SummaryTile } from '../../components/ui/SummaryTile'
import { formatMemory } from '../../utils/format'
import { ClusterSection } from './components/ClusterSection'
import { groupByCluster, summarize } from './dockerSummary'
import { useDocker } from './useDocker'

export function DockerPage() {
  const { containers, hostMemory, unavailable, loading } = useDocker()

  if (loading) return <LoadingState text="connecting to docker…" />
  if (containers.length === 0) {
    if (unavailable === 'module') return <EmptyState text="docker module not installed" hint="add heimdall-docker to the application" />
    if (unavailable === 'daemon') return <ErrorState text="docker daemon not reachable — retrying" />
    return <EmptyState text="no running containers detected" />
  }

  const clusters = groupByCluster(containers)
  const totals = summarize(containers, hostMemory)

  return (
    <div className="p-6 max-w-6xl mx-auto">
      <PageHeader
        title="Docker"
        actions={(
          <div className="flex items-center gap-2 font-mono text-xs text-blue-400">
            <div className="w-1.5 h-1.5 rounded-full bg-blue-400 animate-pulse" />
            {containers.length} containers running
          </div>
        )}
      />
      <StatGrid columns={4} className="mb-6">
        <SummaryTile label="Containers" value={containers.length} sub="all running" accent="blue" />
        <SummaryTile label="Total CPU" value={`${totals.cpu}%`} sub="across all containers" accent="green" />
        <SummaryTile label="Total Memory" value={formatMemory(totals.memory)} sub={`of ${formatMemory(totals.memoryLimit)} available`} accent="violet" />
        <SummaryTile label="Clusters" value={clusters.size} sub={[...clusters.keys()].join(', ')} accent="amber" />
      </StatGrid>
      {[...clusters].map(([cluster, members]) => <ClusterSection key={cluster} cluster={cluster} containers={members} />)}
    </div>
  )
}
