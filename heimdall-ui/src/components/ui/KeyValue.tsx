import { ReactNode } from 'react'

type Emphasis = 'default' | 'highlight' | 'muted'

const VALUE_STYLES: Record<Emphasis, string> = {
  default: 'text-gray-300',
  highlight: 'text-green-400',
  muted: 'text-gray-600 italic',
}

interface RowProps {
  label: ReactNode
  value: ReactNode
  emphasis?: Emphasis
}

export function KeyValueRow({ label, value, emphasis = 'default' }: RowProps) {
  return (
    <div className="flex justify-between items-start gap-3 py-1.5 border-b border-gray-800 last:border-0">
      <span className="font-mono text-xs text-gray-500 shrink-0">{label}</span>
      <span className={`font-mono text-xs text-right break-all ${VALUE_STYLES[emphasis]}`}>{value}</span>
    </div>
  )
}

interface ListProps {
  entries: readonly (readonly [string, ReactNode])[]
  className?: string
}

export function KeyValueList({ entries, className = '' }: ListProps) {
  return (
    <dl className={`font-mono text-xs grid gap-x-3 gap-y-0.5 grid-cols-[auto_1fr] ${className}`}>
      {entries.map(([key, value]) => (
        <div key={key} className="contents">
          <dt className="text-gray-500">{key}</dt>
          <dd className="text-gray-300 break-all">{value}</dd>
        </div>
      ))}
    </dl>
  )
}
