import { SubStat } from './metricTabs'

interface Props {
  stats: SubStat[]
}

export function SubStats({ stats }: Props) {
  return (
    <div className="grid grid-cols-4 gap-2">
      {stats.map(stat => (
        <div key={stat.label} className="bg-gray-800 rounded-lg p-3">
          <div className="text-gray-500 font-mono text-xs mb-1">{stat.label}</div>
          <div className="text-white font-mono text-sm">{stat.value}</div>
        </div>
      ))}
    </div>
  )
}
