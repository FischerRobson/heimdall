import { ReactNode } from 'react'
import { KeyValueRow } from '../../../components/ui/KeyValue'
import { ConnectionInfo } from '../../../types/connections'
import { clockTime } from '../../../utils/time'
import { QuickStat, formatStatValue } from '../connectionStats'

interface Props {
  connection: ConnectionInfo
  stats: QuickStat[]
}

function Tile({ label, children }: { label: string, children: ReactNode }) {
  return (
    <div className="bg-gray-950 rounded-lg p-3">
      <div className="font-mono uppercase tracking-widest text-gray-600 mb-1 text-[8px]">{label}</div>
      {children}
    </div>
  )
}

export function ConnectionDetail({ connection, stats }: Props) {
  return (
    <div className="border-t border-gray-800 px-4 py-4">
      <div className="grid grid-cols-3 gap-3 mb-3">
        {stats.map(stat => (
          <Tile key={stat.label} label={stat.label}>
            <div className={`font-mono text-sm ${stat.warn ? 'text-amber-500' : 'text-gray-200'}`}>{stat.value}</div>
          </Tile>
        ))}
        <Tile label="Checked at">
          <div className="font-mono text-xs text-gray-400">{clockTime(connection.checkedAt)}</div>
        </Tile>
      </div>
      <div className="mt-3">
        <div className="font-mono text-xs tracking-widest uppercase text-gray-700 mb-2">All stats</div>
        {Object.entries(connection.stats).map(([key, value]) => <KeyValueRow key={key} label={key} value={formatStatValue(value)} />)}
      </div>
    </div>
  )
}
