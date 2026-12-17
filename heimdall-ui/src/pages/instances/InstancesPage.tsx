import { EmptyState, ErrorState, LoadingState } from '../../components/PageState'
import { SectionTitle } from '../../components/ui/SectionTitle'
import { Table } from '../../components/ui/Table'
import { Footnote } from '../../components/ui/Text'
import { useResource } from '../../hooks/useResource'
import { HubInfo } from '../../types/hub'
import { METRIC_COLUMNS } from './columns'
import { InstanceRow } from './components/InstanceRow'
import { worstIndex } from './hub'

const COLUMNS = [
  { label: 'instance', className: 'pr-3' },
  { label: 'status', className: 'pr-3' },
  ...METRIC_COLUMNS.map(column => ({ label: column.label, title: column.title, align: 'right' as const, className: 'pr-3' })),
  { label: 'slowest endpoint', className: 'pr-3' },
  { label: 'uptime', className: 'pr-3' },
  { label: 'version' },
]

export function InstancesPage() {
  const { data: hub, error, reload } = useResource<HubInfo>('api/hub', { pollMs: 5000 })

  if (error && !hub) return <div className="p-6"><ErrorState text="could not load the instances" detail={error} onRetry={reload} /></div>
  if (!hub) return <div className="p-6"><LoadingState /></div>
  if (hub.instances.length === 0) {
    return <div className="p-6"><EmptyState text="no instances" hint="list them in heimdall.hub.instances, or discover them with heimdall-kubernetes" /></div>
  }

  const worst = METRIC_COLUMNS.map(column => worstIndex(hub.instances.map(column.value)))

  return (
    <div className="p-6 max-w-full overflow-x-auto">
      <SectionTitle as="h2" className="mb-4">Instances</SectionTitle>
      <Table columns={COLUMNS}>
        {hub.instances.map((instance, row) => (
          <InstanceRow key={instance.name} instance={instance} isWorst={column => worst[column] === row} />
        ))}
      </Table>
      <Footnote>the worst value of each column is highlighted · open an instance for its own dashboard</Footnote>
    </div>
  )
}
