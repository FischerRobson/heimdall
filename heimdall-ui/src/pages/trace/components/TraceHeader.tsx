import { Button } from '../../../components/ui/Button'
import { HttpStatusBadge } from '../../../components/ui/Badge'
import { HttpMethod } from '../../../components/http/HttpMethod'
import { HeimdallTrace, traceLink } from '../../../types/traces'
import { downloadJson, timestampedName } from '../../../utils/download'

interface Props {
  trace: HeimdallTrace
  onClose: () => void
  otelLink: string | null | undefined
}

export function TraceHeader({ trace, onClose, otelLink }: Props) {
  const external = traceLink(otelLink, trace.traceId)
  const exportTrace = () => downloadJson(`${timestampedName('heimdall-trace', new Date(trace.timestamp))}.json`, trace)

  return (
    <div className="flex items-center gap-3 px-4 py-2.5 border-b border-gray-800">
      <HttpMethod method={trace.httpMethod} />
      <span className="font-mono text-xs text-gray-200 flex-1">{trace.path}</span>
      <HttpStatusBadge status={trace.status} />
      <span className="font-mono text-xs text-gray-500">{trace.duration}ms</span>
      {trace.traceId && (
        external
          ? (
            <a
              href={external}
              target="_blank"
              rel="noopener noreferrer"
              title="open in the tracing backend (heimdall.tracing.otel-link)"
              className="font-mono text-xs text-sky-400 hover:underline ml-2"
            >
              trace {trace.traceId.slice(0, 8)}… ↗
            </a>
          )
          : <span className="font-mono text-xs text-gray-600 ml-2" title={`W3C trace id ${trace.traceId}`}>trace {trace.traceId.slice(0, 8)}…</span>
      )}
      <Button size="xs" className="ml-2" onClick={exportTrace} title="export this trace as JSON">json</Button>
      <Button size="xs" variant="quiet" className="ml-2" onClick={onClose} aria-label="close trace">✕</Button>
    </div>
  )
}
