import { Table, TableRow } from '../../../components/ui/Table'
import { BufferPool } from '../../../types/metrics'

interface Props {
  buffers: BufferPool[]
}

const COLUMNS = [
  { label: 'pool' },
  { label: 'count', align: 'right' as const },
  { label: 'used MB', align: 'right' as const },
  { label: 'capacity MB', align: 'right' as const },
]

export function BufferPoolsTable({ buffers }: Props) {
  return (
    <Table columns={COLUMNS}>
      {buffers.map(buffer => (
        <TableRow key={buffer.name}>
          <td className="py-1.5 text-gray-200">{buffer.name}</td>
          <td className="py-1.5 text-right text-gray-400">{buffer.count}</td>
          <td className="py-1.5 text-right text-gray-300">{buffer.usedMb}</td>
          <td className="py-1.5 text-right text-gray-500">{buffer.capacityMb}</td>
        </TableRow>
      ))}
    </Table>
  )
}
