import { EmptyState } from '../../../components/PageState'
import { Table, TableRow } from '../../../components/ui/Table'
import { Footnote } from '../../../components/ui/Text'
import { GcEvent } from '../../../types/metrics'
import { clockTime } from '../../../utils/time'

interface Props {
  events: GcEvent[]
}

const COLUMNS = [
  { label: 'time' },
  { label: 'collector' },
  { label: 'cause' },
  { label: 'ms', align: 'right' as const },
  { label: 'heap before → after', align: 'right' as const },
]

function describe(event: GcEvent) {
  return `${clockTime(event.timestamp)} · ${event.collector} · ${event.durationMs} ms · ${event.cause} · freed ${event.freedMb} MB`
}

export function GcTimeline({ events }: Props) {
  if (events.length === 0) return <EmptyState text="no collection seen yet" hint="collections show up here as the JVM announces them" />
  const shown = [...events].reverse().slice(-80)
  const longest = Math.max(1, ...shown.map(event => event.durationMs))

  return (
    <div>
      <div className="flex items-end gap-0.5 h-24 border-b border-gray-800">
        {shown.map((event, index) => (
          <div
            key={`${event.timestamp}-${index}`}
            className={`flex-1 min-w-[3px] rounded-t ${event.action.includes('major') ? 'bg-rose-400' : 'bg-orange-400'}`}
            style={{ height: `${Math.max(3, (event.durationMs / longest) * 100)}%` }}
            title={describe(event)}
          />
        ))}
      </div>
      <Footnote className="mt-1 mb-4">last {shown.length} collections · longest {longest} ms · red = major</Footnote>
      <Table columns={COLUMNS}>
        {events.slice(0, 12).map((event, index) => (
          <TableRow key={`${event.timestamp}-${index}`}>
            <td className="py-1 pr-3 text-gray-500">{clockTime(event.timestamp)}</td>
            <td className="py-1 pr-3 text-gray-200">{event.collector}</td>
            <td className="py-1 pr-3 text-gray-400">{event.cause}</td>
            <td className="py-1 pr-3 text-right text-orange-300">{event.durationMs}</td>
            <td className="py-1 text-right text-gray-400">{event.heapBeforeMb} → {event.heapAfterMb} MB</td>
          </TableRow>
        ))}
      </Table>
    </div>
  )
}
