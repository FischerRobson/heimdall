import { Disclosure } from '../../../components/ui/Disclosure'
import { HttpStatusBadge } from '../../../components/ui/Badge'
import { HttpMethod } from '../../../components/http/HttpMethod'
import { HeimdallTrace } from '../../../types/traces'
import { clockTime } from '../../../utils/time'
import { TraceDetail } from './TraceDetail'

interface Props {
  trace: HeimdallTrace
  open: boolean
  onToggle: () => void
  otelLink: string | null | undefined
}

export function TraceRow({ trace, open, onToggle, otelLink }: Props) {
  return (
    <Disclosure
      open={open}
      onToggle={onToggle}
      className={open ? 'border-gray-600 bg-gray-900' : 'border-gray-800 bg-gray-950'}
      header={
        <>
          <HttpMethod method={trace.httpMethod} className="w-12 shrink-0" />
          <span className="font-mono text-xs text-gray-200 flex-1">{trace.path}</span>
          <HttpStatusBadge status={trace.status} />
          <span className="font-mono text-xs text-gray-500 shrink-0 w-14 text-right">{trace.duration}ms</span>
          <span className="font-mono text-gray-700 shrink-0 text-[9px]">{trace.spans.length} spans</span>
          <span className="font-mono text-gray-600 shrink-0 text-[10px]">{clockTime(trace.timestamp)}</span>
        </>
      }
    >
      <TraceDetail trace={trace} onClose={onToggle} otelLink={otelLink} />
    </Disclosure>
  )
}
