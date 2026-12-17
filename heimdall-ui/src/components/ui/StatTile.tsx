import { ReactNode } from 'react'

export type StatTone = 'default' | 'warn' | 'danger'

const TONES: Record<StatTone, { label: string, value: string }> = {
  default: { label: 'text-gray-400', value: 'text-white' },
  warn: { label: 'text-amber-400', value: 'text-amber-400' },
  danger: { label: 'text-red-400', value: 'text-red-400' },
}

interface Props {
  label: ReactNode
  value: ReactNode
  unit?: string
  sub?: ReactNode
  tone?: StatTone
  title?: string
}

export function StatTile({ label, value, unit, sub, tone = 'default', title }: Props) {
  const colors = TONES[tone]
  return (
    <div className="bg-gray-800 rounded-lg p-3" title={title}>
      <p className={`text-xs font-mono mb-1 ${colors.label}`}>{label}</p>
      <p className={`text-xl font-mono ${colors.value}`}>
        {value}
        {unit && <span className="text-gray-500 text-sm"> {unit}</span>}
      </p>
      {sub && <p className="text-gray-600 text-xs font-mono mt-0.5">{sub}</p>}
    </div>
  )
}

interface GridProps {
  columns?: 2 | 3 | 4
  className?: string
  children: ReactNode
}

const COLUMNS = { 2: 'grid-cols-2', 3: 'grid-cols-3', 4: 'grid-cols-4' }

export function StatGrid({ columns = 2, className = '', children }: GridProps) {
  return <div className={`grid ${COLUMNS[columns]} gap-3 ${className}`}>{children}</div>
}
