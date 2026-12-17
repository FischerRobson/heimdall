import { QuickStat } from '../connectionStats'

interface Props {
  stats: QuickStat[]
}

export function QuickStats({ stats }: Props) {
  return (
    <div className="grid border-t border-gray-800" style={{ gridTemplateColumns: `repeat(${stats.length}, 1fr)` }}>
      {stats.map(stat => (
        <div key={stat.label} className="px-3 py-2 border-r border-gray-800 last:border-0">
          <div className="font-mono uppercase tracking-widest text-gray-600 mb-1 text-[8px]">{stat.label}</div>
          <div className={`font-mono text-xs ${stat.warn ? 'text-amber-500' : 'text-gray-400'}`}>{stat.value}</div>
        </div>
      ))}
    </div>
  )
}
