import { PodEvent } from '../../../types/kubernetes'

interface Props {
  events: PodEvent[]
}

export function PodEvents({ events }: Props) {
  if (events.length === 0) return null
  return (
    <div className="border-t border-gray-800 pt-2 mt-2 grid gap-0.5">
      {events.map((event, index) => (
        <div key={index} className="font-mono text-xs">
          <span className={event.type === 'Warning' ? 'text-amber-400' : 'text-gray-500'}>{event.reason}</span>
          <span className="text-gray-400"> {event.message}</span>
          {event.count && event.count > 1 && <span className="text-gray-600"> ×{event.count}</span>}
          {event.lastSeen && <span className="text-gray-600"> · {event.lastSeen}</span>}
        </div>
      ))}
    </div>
  )
}
