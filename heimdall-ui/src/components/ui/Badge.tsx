import { ReactNode } from 'react'

export type BadgeTone = 'success' | 'danger' | 'warning' | 'info' | 'neutral' | 'violet'

const TONES: Record<BadgeTone, string> = {
  success: 'bg-green-950 text-green-400',
  danger: 'bg-red-950 text-red-400',
  warning: 'bg-amber-950 text-amber-400',
  info: 'bg-sky-950 text-sky-400',
  neutral: 'bg-gray-800 text-gray-500',
  violet: 'bg-violet-950 text-violet-300',
}

interface Props {
  tone?: BadgeTone
  title?: string
  className?: string
  children: ReactNode
}

export function Badge({ tone = 'neutral', title, className = '', children }: Props) {
  return (
    <span title={title} className={`font-mono text-xs px-2 py-0.5 rounded shrink-0 ${TONES[tone]} ${className}`}>
      {children}
    </span>
  )
}

export function UpDownBadge({ status }: { status: string }) {
  return <Badge tone={status === 'UP' ? 'success' : 'danger'}>{status}</Badge>
}

export function HttpStatusBadge({ status }: { status: number }) {
  return <Badge tone={status < 400 ? 'success' : 'danger'}>{status}</Badge>
}

interface CountProps {
  count: number
}

export function CountBadge({ count }: CountProps) {
  return <span className="font-mono text-xs px-1.5 py-0.5 rounded bg-gray-800 text-gray-500">{count}</span>
}
