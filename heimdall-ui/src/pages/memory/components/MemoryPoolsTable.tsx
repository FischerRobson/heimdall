import { Table, TableRow } from '../../../components/ui/Table'
import { MemoryPool } from '../../../types/metrics'
import { PoolUsageBar } from './PoolUsageBar'

interface Props {
  pools: MemoryPool[]
}

const COLUMNS = [
  { label: 'pool' },
  { label: 'used', align: 'right' as const, className: 'pr-3' },
  { label: 'committed', align: 'right' as const, className: 'pr-3' },
  { label: 'max', align: 'right' as const, className: 'pr-3' },
  {},
]

function Group({ label, className, pools }: { label: string, className: string, pools: MemoryPool[] }) {
  return (
    <>
      <tr><td colSpan={5} className={`pb-1 tracking-widest uppercase text-[10px] ${className}`}>{label}</td></tr>
      {pools.map(pool => (
        <TableRow key={pool.name}>
          <td className="py-1.5 pr-3 text-gray-200 whitespace-nowrap">{pool.name}</td>
          <td className="py-1.5 pr-3 text-right text-gray-300">{pool.usedMb}</td>
          <td className="py-1.5 pr-3 text-right text-gray-500">{pool.committedMb}</td>
          <td className="py-1.5 pr-3 text-right text-gray-500">{pool.maxMb ?? '∞'}</td>
          <td className="py-1.5 w-1/3"><PoolUsageBar used={pool.usedMb} committed={pool.committedMb} max={pool.maxMb} /></td>
        </TableRow>
      ))}
    </>
  )
}

export function MemoryPoolsTable({ pools }: Props) {
  return (
    <Table columns={COLUMNS}>
      <Group label="heap" className="pt-2 text-green-400" pools={pools.filter(pool => pool.type === 'HEAP')} />
      <Group label="non-heap" className="pt-3 text-teal-400" pools={pools.filter(pool => pool.type === 'NON_HEAP')} />
    </Table>
  )
}
