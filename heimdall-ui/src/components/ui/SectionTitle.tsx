import { ReactNode } from 'react'
import { CountBadge } from './Badge'

interface Props {
  as?: 'h2' | 'h3' | 'span'
  count?: number
  actions?: ReactNode
  className?: string
  children: ReactNode
}

export function SectionTitle({ as: Tag = 'h3', count, actions, className = 'mb-2', children }: Props) {
  if (count === undefined && !actions) {
    return <Tag className={`font-mono text-xs tracking-widest uppercase text-gray-500 ${className}`}>{children}</Tag>
  }
  return (
    <div className={`flex items-center justify-between gap-2 ${className}`}>
      <Tag className="font-mono text-xs tracking-widest uppercase text-gray-500">{children}</Tag>
      <div className="flex items-center gap-2">
        {actions}
        {count !== undefined && <CountBadge count={count} />}
      </div>
    </div>
  )
}
