import { PinnedEvent } from '../../../types/profiling'
import { EmptyState } from '../../../components/PageState'
import { SectionTitle } from '../../../components/ui/SectionTitle'
import { TableRow } from '../../../components/ui/Table'
import { useSelection } from '../../../hooks/useSelection'
import { applicationFrame } from '../../../utils/format'
import { clockTime } from '../../../utils/time'

interface Props {
  events: PinnedEvent[]
}

export function PinnedTable({ events }: Props) {
  const { isSelected, toggle } = useSelection<number>()

  return (
    <section>
      <SectionTitle as="h2" className="mb-3">
        Virtual thread pinning <span className="text-gray-600 normal-case tracking-normal">(≥ 20 ms, while sampling)</span>
      </SectionTitle>
      {events.length === 0
        ? <EmptyState text="no pinning recorded" hint="a virtual thread blocked while holding its carrier (synchronized before JDK 24, native frames) shows up here" />
        : (
          <table className="w-full font-mono text-xs">
            <tbody>
              {events.map((event, index) => (
                <TableRow key={`${event.timestamp}-${index}`} className="align-top">
                  <td className="py-1 pr-3 text-gray-500 whitespace-nowrap">{clockTime(event.timestamp)}</td>
                  <td className="py-1 pr-3 text-amber-400 whitespace-nowrap">{event.durationMs} ms</td>
                  <td className="py-1 pr-3 text-gray-400">{event.thread}</td>
                  <td className="py-1">
                    <button onClick={() => toggle(index)} className="text-left text-gray-200 hover:text-white" aria-expanded={isSelected(index)}>
                      {applicationFrame(event.stackTrace)}
                    </button>
                    {isSelected(index) && <pre className="mt-1 text-gray-500 whitespace-pre-wrap">{event.stackTrace.join('\n')}</pre>}
                  </td>
                </TableRow>
              ))}
            </tbody>
          </table>
        )}
    </section>
  )
}
