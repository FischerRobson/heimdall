import { ReactNode } from 'react'
import { CopyButton } from '../../../components/CopyButton'
import { HeimdallSpan } from '../../../types/traces'
import { layerTone } from '../../../utils/colors'

interface Props {
  span: HeimdallSpan
  traceStart: number
}

function Field({ label, children, className = 'text-gray-200' }: { label: string, children: ReactNode, className?: string }) {
  return (
    <div>
      <div className="font-mono text-xs text-gray-600 uppercase tracking-widest mb-1">{label}</div>
      <div className={`font-mono text-xs ${className}`}>{children}</div>
    </div>
  )
}

export function SpanDetail({ span, traceStart }: Props) {
  const tags = Object.entries(span.tags ?? {})

  return (
    <div className="mx-2 mb-2 bg-gray-950 border border-gray-800 rounded-lg p-3">
      <div className="grid grid-cols-3 gap-3 mb-3">
        <Field label="Layer" className={layerTone(span.layer).text}>{span.layer}</Field>
        <Field label="Duration">{span.duration}ms</Field>
        <Field label="Start">+{span.startTime - traceStart}ms</Field>
      </div>
      {span.error && (
        <div className="bg-red-950 border border-red-900 rounded p-2 mb-2 font-mono text-xs text-red-400 flex items-start justify-between gap-2">
          <span className="break-all">{span.error}</span>
          <CopyButton text={`${span.className}.${span.methodName}(): ${span.error}`} />
        </div>
      )}
      {tags.length > 0 && (
        <div className="flex flex-wrap gap-1.5">
          {tags.map(([key, value]) => (
            <div key={key} className="font-mono text-xs bg-gray-900 border border-gray-800 rounded px-2 py-0.5 text-gray-500">
              {key}: <span className="text-gray-300">{value}</span>
            </div>
          ))}
        </div>
      )}
    </div>
  )
}
