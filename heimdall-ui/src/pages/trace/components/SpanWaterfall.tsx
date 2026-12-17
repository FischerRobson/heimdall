import { useMemo } from 'react'
import { useSelection } from '../../../hooks/useSelection'
import { HeimdallSpan, HeimdallTrace } from '../../../types/traces'
import { layerTone } from '../../../utils/colors'
import { SpanRow } from './SpanRow'

const LAYERS = ['resource', 'service', 'repository', 'http-client', 'sql', 'unknown']
const TICKS = [0, 25, 50, 75, 100]
const COLUMNS = 'grid-cols-[220px_1fr_64px]'

interface Props {
  trace: HeimdallTrace
}

function childrenByParent(spans: HeimdallSpan[]) {
  const map = new Map<string | null, HeimdallSpan[]>()
  for (const span of spans) {
    const key = span.parentId ?? null
    map.set(key, [...(map.get(key) ?? []), span])
  }
  return map
}

export function SpanWaterfall({ trace }: Props) {
  const selection = useSelection<string>(null)
  const children = useMemo(() => childrenByParent(trace.spans), [trace.spans])

  const renderTree = (span: HeimdallSpan, depth: number) => (
    <div key={span.id}>
      <SpanRow
        span={span}
        depth={depth}
        trace={trace}
        selected={selection.isSelected(span.id)}
        onSelect={() => selection.toggle(span.id)}
      />
      {(children.get(span.id) ?? []).map(child => renderTree(child, depth + 1))}
    </div>
  )

  return (
    <div className="p-3">
      <div className={`grid gap-2 px-2 pb-2 mb-1 border-b border-gray-800 ${COLUMNS}`}>
        {['Span', 'Timeline', 'Duration'].map(heading => (
          <div key={heading} className={`font-mono text-gray-700 uppercase tracking-widest text-[9px] ${heading === 'Duration' ? 'text-right' : ''}`}>
            {heading}
          </div>
        ))}
      </div>
      {trace.spans.length === 0
        ? <div className="font-mono text-xs text-gray-700 text-center py-6">no spans recorded</div>
        : (children.get(null) ?? []).map(root => renderTree(root, 0))}
      <div className="flex justify-between px-2 mt-2 pt-2 border-t border-gray-800">
        {TICKS.map(percent => (
          <span key={percent} className="font-mono text-gray-700 text-[8px]">{Math.round(trace.duration * percent / 100)}ms</span>
        ))}
      </div>
      <div className="flex gap-4 px-2 mt-3">
        {LAYERS.map(layer => <LegendItem key={layer} label={layer} color={layerTone(layer).bg} />)}
        <LegendItem label="error" color="bg-red-500" />
      </div>
    </div>
  )
}

function LegendItem({ label, color }: { label: string, color: string }) {
  return (
    <div className="flex items-center gap-1.5">
      <div className={`w-2 h-2 rounded-sm opacity-80 ${color}`} />
      <span className="font-mono text-gray-600 text-[9px]">{label}</span>
    </div>
  )
}
