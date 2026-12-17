import { EmptyState } from '../../../components/PageState'
import { Alert } from '../../../types/alerts'
import { ago } from '../../../utils/time'

const STATUS_CLASS: Record<Alert['status'], string> = {
  firing: 'border-rose-500 text-rose-400 bg-rose-400/5',
  pending: 'border-amber-500 text-amber-400 bg-amber-400/5',
  resolved: 'border-gray-700 text-gray-500',
}

interface Props {
  alerts: Alert[]
  now: number
}

export function ActiveAlerts({ alerts, now }: Props) {
  if (alerts.length === 0) return <EmptyState text="all clear" hint="nothing above its threshold" />

  return (
    <ul className="space-y-2">
      {alerts.map(alert => (
        <li key={alert.id} className={`border rounded-lg px-3 py-2 font-mono text-xs flex gap-3 items-baseline ${STATUS_CLASS[alert.status]}`}>
          <span className="uppercase tracking-widest w-16 shrink-0">{alert.status}</span>
          <span className="text-gray-200">{alert.message}</span>
          <span className="ml-auto text-gray-500 shrink-0">
            {alert.status === 'firing' ? `firing ${ago(alert.firedAt, now)}` : `above since ${ago(alert.startedAt, now)}`}
          </span>
        </li>
      ))}
    </ul>
  )
}
