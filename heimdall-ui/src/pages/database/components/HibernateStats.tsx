import { MicroLabel } from '../../../components/ui/Panel'
import { formatCount } from '../../../utils/format'

const CARDS: { key: string, label: string }[] = [
  { key: 'queries', label: 'queries' },
  { key: 'statementsPrepared', label: 'statements' },
  { key: 'transactions', label: 'transactions' },
  { key: 'entitiesLoaded', label: 'entities loaded' },
  { key: 'entitiesFetched', label: 'entities fetched' },
  { key: 'collectionsFetched', label: 'collections fetched' },
  { key: 'secondLevelCacheHits', label: '2nd-level cache hits' },
  { key: 'secondLevelCacheMisses', label: '2nd-level cache misses' },
  { key: 'optimisticFailures', label: 'optimistic failures' },
]

interface Props {
  stats: Record<string, number | string | null>
}

export function HibernateStats({ stats }: Props) {
  return (
    <div className="grid grid-cols-3 gap-3 mb-6">
      {CARDS.map(card => (
        <div key={card.key} className="bg-gray-900 border border-gray-800 rounded-lg px-3 py-2">
          <MicroLabel className="block">{card.label}</MicroLabel>
          <div className="font-mono text-lg text-gray-200">{formatCount(Number(stats[card.key] ?? 0))}</div>
        </div>
      ))}
    </div>
  )
}
