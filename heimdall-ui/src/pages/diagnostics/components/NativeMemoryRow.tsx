import { TableRow } from '../../../components/ui/Table'
import { NativeMemory } from '../../../types/diagnostics'
import { formatBytes } from '../../../utils/format'

interface Props {
  category: NativeMemory['categories'][number]
  max: number
}

export function NativeMemoryRow({ category, max }: Props) {
  return (
    <TableRow>
      <td className="py-1 pr-3 text-gray-200 w-40">{category.name}</td>
      <td className="py-1 pr-3 w-1/2">
        <div className="relative h-2.5 bg-gray-800 rounded" title={`reserved ${formatBytes(category.reservedBytes)}`}>
          <div className="absolute inset-y-0 left-0 bg-gray-600/60 rounded" style={{ width: `${(category.reservedBytes / max) * 100}%` }} />
          <div className="absolute inset-y-0 left-0 bg-green-400 rounded" style={{ width: `${(category.committedBytes / max) * 100}%` }} />
        </div>
      </td>
      <td className="py-1 pr-3 text-right text-gray-300">{formatBytes(category.committedBytes)}</td>
      <td className="py-1 text-right text-gray-600">{formatBytes(category.reservedBytes)}</td>
    </TableRow>
  )
}
