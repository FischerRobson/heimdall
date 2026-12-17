import { HeimdallSpan, HeimdallTrace } from '../../../types/traces'
import { layerTone } from '../../../utils/colors'
import { SpanDetail } from './SpanDetail'

interface Props {
  span: HeimdallSpan
  depth: number
  trace: HeimdallTrace
  selected: boolean
  onSelect: () => void
}

function barGeometry(span: HeimdallSpan, trace: HeimdallTrace) {
  const total = trace.duration
  if (total <= 0) return { left: 0, width: 0.5 }
  const offset = Math.max(span.startTime - trace.startTime, 0)
  const width = Math.min(Math.max(span.duration / total * 100, 0.5), 100)
  return { left: Math.min(offset / total * 100, 100 - width), width }
}

function durationColor(duration: number, total: number) {
  if (duration > total * 0.7) return 'text-red-400'
  if (duration > total * 0.4) return 'text-amber-400'
  return 'text-gray-500'
}

export function SpanRow({ span, depth, trace, selected, onSelect }: Props) {
  const { left, width } = barGeometry(span, trace)
  const bar = span.error ? 'bg-red-500' : layerTone(span.layer).bg

  return (
    <>
      <button
        type="button"
        aria-expanded={selected}
        onClick={onSelect}
        className={`w-full text-left grid grid-cols-[220px_1fr_64px] gap-2 items-center py-1 px-2 rounded transition-colors ${selected ? 'bg-gray-800' : 'hover:bg-white/5'}`}
      >
        <span className="flex items-center overflow-hidden">
          <span className="shrink-0" style={{ width: depth * 16 }} />
          {depth > 0 && (
            <span className="w-3 h-3 shrink-0 relative mr-1">
              <span className="absolute left-0 top-1/2 w-3 h-px bg-gray-700" />
              <span className="absolute left-0 top-0 w-px h-1/2 bg-gray-700" />
            </span>
          )}
          <span className="font-mono text-xs truncate">
            <span className="text-gray-500">{span.className}.</span>
            <span className="text-gray-200">{span.methodName}()</span>
            {span.error && <span className="text-red-400 ml-1.5">● err</span>}
          </span>
        </span>
        <span className="relative h-4">
          <span
            className={`absolute h-3 top-0.5 rounded-sm min-w-[3px] ${bar} ${selected ? 'opacity-100' : 'opacity-60'}`}
            style={{ left: `${left}%`, width: `${width}%` }}
          />
        </span>
        <span className={`font-mono text-xs text-right ${durationColor(span.duration, trace.duration)}`}>{span.duration}ms</span>
      </button>
      {selected && <SpanDetail span={span} traceStart={trace.startTime} />}
    </>
  )
}
