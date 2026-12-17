import { TableRow } from '../../../components/ui/Table'
import { InstanceSummary } from '../../../types/hub'
import { METRIC_COLUMNS, STATUS_COLORS } from '../columns'
import { dashboardUrl } from '../hub'

interface Props {
  instance: InstanceSummary
  isWorst: (column: number) => boolean
}

export function InstanceRow({ instance, isWorst }: Props) {
  const labels = Object.entries(instance.labels).map(([key, value]) => ` · ${key} ${value}`).join('')

  return (
    <TableRow className="align-top">
      <td className="py-1.5 pr-3">
        <a href={dashboardUrl(instance)} target="_blank" rel="noopener noreferrer" className="text-sky-300 hover:underline">{instance.name}</a>
        <div className="text-gray-600 text-[10px]">{instance.source}{labels}</div>
      </td>
      <td className="py-1.5 pr-3">
        <span className={STATUS_COLORS[instance.status] ?? 'text-red-400'} title={instance.error ?? undefined}>{instance.status}</span>
      </td>
      {METRIC_COLUMNS.map((column, index) => {
        const value = column.value(instance)
        return (
          <td key={column.label} className={`py-1.5 pr-3 text-right ${isWorst(index) ? 'text-rose-300' : 'text-gray-300'}`}>
            {value == null ? '–' : column.format(value)}
          </td>
        )
      })}
      <td className="py-1.5 pr-3 text-gray-400 break-all">{instance.worstEndpoint ?? '–'}</td>
      <td className="py-1.5 pr-3 text-gray-400">{instance.uptime ?? '–'}</td>
      <td className="py-1.5 text-gray-500">{instance.version ?? '–'}</td>
    </TableRow>
  )
}
