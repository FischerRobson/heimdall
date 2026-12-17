import { Table, TableRow } from '../../../components/ui/Table'
import { deltaTone } from '../../../utils/colors'
import { formatBytes, formatCount, signed } from '../../../utils/format'
import { HistogramRow } from '../histogram'

interface Props {
  rows: HistogramRow[]
  totalBytes: number
  compared: boolean
}

function Delta({ value, format, className = 'pr-3' }: { value: number | null, format: (value: number) => string, className?: string }) {
  return <td className={`py-1 text-right ${deltaTone(value)} ${className}`}>{value == null ? '–' : signed(format(value), value)}</td>
}

export function HistogramTable({ rows, totalBytes, compared }: Props) {
  const columns = [
    { label: 'class' },
    { label: 'instances', align: 'right' as const },
    { label: 'size', align: 'right' as const },
    { label: '%', align: 'right' as const },
    compared && { label: 'Δ size', align: 'right' as const },
    compared && { label: 'Δ instances', align: 'right' as const },
  ]

  return (
    <div className="max-h-[32rem] overflow-y-auto">
      <Table columns={columns} stickyHead>
        {rows.map(row => (
          <TableRow key={row.className}>
            <td className="py-1 pr-3 text-gray-200 break-all" title={row.module ?? undefined}>{row.className}</td>
            <td className="py-1 pr-3 text-right text-gray-400">{formatCount(row.instances)}</td>
            <td className="py-1 pr-3 text-right text-gray-300">{formatBytes(row.bytes)}</td>
            <td className="py-1 pr-3 text-right text-gray-500">{totalBytes ? ((row.bytes / totalBytes) * 100).toFixed(1) : '–'}</td>
            {compared && <Delta value={row.deltaBytes} format={formatBytes} />}
            {compared && <Delta value={row.deltaInstances} format={formatCount} className="" />}
          </TableRow>
        ))}
      </Table>
    </div>
  )
}
