import { Table, TableRow } from '../../../components/ui/Table'
import { SqlStats } from '../../../types/database'
import { formatCount } from '../../../utils/format'

const COLUMNS = [
  { label: 'statement' },
  { label: 'count', align: 'right' as const },
  { label: 'avg', align: 'right' as const },
  { label: 'max', align: 'right' as const },
  { label: 'total', align: 'right' as const },
]

interface Props {
  rows: SqlStats[]
}

function millis(row: SqlStats, value: number) {
  return row.timed ? `${value} ms` : '–'
}

export function SqlTable({ rows }: Props) {
  return (
    <Table columns={COLUMNS}>
      {rows.map(row => (
        <TableRow key={row.sql} className="align-top">
          <td className="py-1 pr-3 text-gray-300 break-all">{row.sql}</td>
          <td className="py-1 pr-3 text-right text-gray-200">{formatCount(row.count)}</td>
          <td className="py-1 pr-3 text-right text-gray-400">{millis(row, row.avgMs)}</td>
          <td className="py-1 pr-3 text-right text-gray-400">{millis(row, row.maxMs)}</td>
          <td className="py-1 text-right text-gray-400">{millis(row, row.totalMs)}</td>
        </TableRow>
      ))}
    </Table>
  )
}
