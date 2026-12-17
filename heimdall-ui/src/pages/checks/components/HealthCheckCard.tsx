import { UpDownBadge } from '../../../components/ui/Badge'
import { KeyValueList } from '../../../components/ui/KeyValue'
import { HealthCheckState } from '../../../types/checks'
import { ago } from '../../../utils/time'

interface Props {
  check: HealthCheckState
}

export function HealthCheckCard({ check }: Props) {
  const data = Object.entries(check.data).map(([key, value]) => [key, String(value)] as const)

  return (
    <div className={`bg-gray-900 border rounded-lg p-3 ${check.status === 'UP' ? 'border-gray-800' : 'border-red-900'}`}>
      <div className="flex items-center gap-2 mb-2">
        <span className="font-mono text-sm text-gray-200 truncate" title={check.name}>{check.name}</span>
        <span className="ml-auto"><UpDownBadge status={check.status} /></span>
      </div>
      <div className="font-mono text-gray-600 mb-2 text-[10px]">
        {check.kinds.join(' · ')} · {check.status.toLowerCase()} for {ago(check.since).replace(' ago', '')}
      </div>
      {data.length > 0 && <KeyValueList entries={data} />}
    </div>
  )
}
