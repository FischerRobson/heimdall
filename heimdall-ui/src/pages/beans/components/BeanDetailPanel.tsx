import { BeanNode, BeanStats } from '../../../types/beans'
import { plural } from '../../../utils/format'
import { healthColor, scopeColor } from '../beanColors'
import { Connections, packageOf } from '../beanGraph'
import { MethodTable } from './MethodTable'

interface Props {
  bean: BeanNode
  connections: Connections
  stats: BeanStats | undefined
}

export function BeanDetailPanel({ bean, connections, stats }: Props) {
  const rows = [
    ['scope', bean.scope],
    ['package', packageOf(bean.fullClass) || '—'],
    ['depends on', plural(connections.children.length, 'bean')],
    ['used by', plural(connections.parents.length, 'bean')],
  ]
  const titleColor = stats ? healthColor(stats.health).text : scopeColor(bean.scope).text

  return (
    <div className={`absolute top-3 right-3 bg-gray-950 border border-gray-700 rounded-lg p-3 overflow-y-auto max-h-[calc(100%-24px)] ${stats ? 'w-96' : 'w-48'}`}>
      <div className="font-mono text-sm font-medium mb-3" style={{ color: titleColor }}>{bean.name}</div>
      <div className="flex flex-col gap-1.5">
        {rows.map(([label, value]) => (
          <div key={label} className="flex justify-between font-mono text-xs">
            <span className="text-gray-500">{label}</span>
            <span className="text-gray-300">{value}</span>
          </div>
        ))}
      </div>
      {stats
        ? <MethodTable methods={stats.methods} />
        : <div className="mt-3 font-mono text-xs text-gray-600">no calls recorded — add @HeimdallMonitor to collect stats</div>}
    </div>
  )
}
