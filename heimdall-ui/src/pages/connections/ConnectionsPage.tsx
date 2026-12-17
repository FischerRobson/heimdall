import { EmptyState, ErrorState, LoadingState } from '../../components/PageState'
import { PageHeader } from '../../components/ui/Page'
import { StatGrid } from '../../components/ui/StatTile'
import { SummaryTile } from '../../components/ui/SummaryTile'
import { LiveDot } from '../../components/ui/Text'
import { TypeSection } from './components/TypeSection'
import { countByStatus, groupByType } from './connectionStats'
import { useConnections } from './useConnections'

export function ConnectionsPage() {
  const { connections, error, loading } = useConnections()

  if (loading) return <LoadingState text="detecting connections…" />
  if (error && connections.length === 0) return <ErrorState text="could not read the connections — retrying" detail={error} />
  if (connections.length === 0) {
    return <EmptyState text="no connections detected" hint="datasources (Agroal, HikariCP), Redis, Kafka and RabbitMQ clients show up here when the application uses them" />
  }

  return (
    <div className="p-6 max-w-full">
      <PageHeader title="Connections" actions={<LiveDot>{connections.length} detected</LiveDot>} />
      <StatGrid columns={4} className="mb-6">
        <SummaryTile label="Total" value={connections.length} sub="connections" accent="blue" />
        <SummaryTile label="Healthy" value={countByStatus(connections, 'UP')} sub="status UP" accent="green" />
        <SummaryTile label="Degraded" value={countByStatus(connections, 'DEGRADED')} sub="needs attention" accent="amber" />
        <SummaryTile label="Down" value={countByStatus(connections, 'DOWN')} sub="unreachable" accent="rose" />
      </StatGrid>
      {groupByType(connections).map(([type, members]) => <TypeSection key={type} type={type} connections={members} />)}
    </div>
  )
}
