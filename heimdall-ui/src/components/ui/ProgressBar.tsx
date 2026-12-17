import { ReactNode } from 'react'

interface Props {
  percent: number
  color?: string
  size?: 'xs' | 'sm' | 'md'
  label?: string
}

const HEIGHTS = { xs: 'h-1', sm: 'h-1.5', md: 'h-2' }

export function ProgressBar({ percent, color = 'bg-green-400', size = 'md', label }: Props) {
  const width = Math.max(0, Math.min(100, percent))
  return (
    <div
      className={`w-full bg-gray-800 rounded-full ${HEIGHTS[size]}`}
      role="progressbar"
      aria-valuenow={Math.round(width)}
      aria-valuemin={0}
      aria-valuemax={100}
      aria-label={label}
    >
      <div className={`${color} ${HEIGHTS[size]} rounded-full transition-all duration-500`} style={{ width: `${width}%` }} />
    </div>
  )
}

interface UsageProps {
  label: ReactNode
  percent: number
  color?: string
  detail?: ReactNode
}

export function UsageBar({ label, percent, color, detail }: UsageProps) {
  return (
    <div>
      <div className="flex justify-between text-xs font-mono text-gray-400 mb-1">
        <span>{label}</span>
        <span>{detail ?? `${percent}%`}</span>
      </div>
      <ProgressBar percent={percent} color={color} label={typeof label === 'string' ? label : undefined} />
    </div>
  )
}
