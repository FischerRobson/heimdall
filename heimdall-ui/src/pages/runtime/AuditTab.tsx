import { EmptyState, ErrorState, LoadingState } from '../../components/PageState'
import { Table, TableRow } from '../../components/ui/Table'
import { useResource } from '../../hooks/useResource'
import { AuditEntry } from '../../types/runtime'

const COLUMNS = [{ label: 'when' }, { label: 'who' }, { label: 'action' }, { label: 'result', align: 'right' as const }]

export function AuditTab() {
  const { data: entries, error, reload } = useResource<AuditEntry[]>('api/audit', { pollMs: 5000 })

  if (error && !entries) return <ErrorState text="could not load the audit log" detail={error} onRetry={reload} />
  if (!entries) return <LoadingState />
  if (entries.length === 0) return <EmptyState text="no actions yet" hint="heap dumps, GCs, log level changes, job and cache actions, logins and refused attempts show up here" />

  return (
    <Table columns={COLUMNS}>
      {entries.map((entry, index) => (
        <TableRow key={`${entry.timestamp}-${index}`}>
          <td className="py-1 pr-3 text-gray-500">{new Date(entry.timestamp).toLocaleString()}</td>
          <td className="py-1 pr-3 text-gray-300">{entry.actor} <span className="text-gray-600">· {entry.role} · {entry.address ?? '?'}</span></td>
          <td className="py-1 pr-3 text-gray-200 break-all">{entry.method} {entry.path}</td>
          <td className={`py-1 text-right ${entry.status >= 400 ? 'text-rose-400' : 'text-green-400'}`}>{entry.status}</td>
        </TableRow>
      ))}
    </Table>
  )
}
