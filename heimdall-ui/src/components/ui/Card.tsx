import { ReactNode } from 'react'

export type Accent = 'green' | 'blue' | 'purple' | 'violet' | 'amber' | 'teal' | 'sky' | 'rose' | 'gray'

export const ACCENT_TEXT: Record<Accent, string> = {
  green: 'text-green-400',
  blue: 'text-blue-400',
  purple: 'text-purple-400',
  violet: 'text-violet-400',
  amber: 'text-amber-400',
  teal: 'text-teal-400',
  sky: 'text-sky-400',
  rose: 'text-rose-400',
  gray: 'text-gray-500',
}

interface Props {
  title?: ReactNode
  accent?: Accent
  actions?: ReactNode
  className?: string
  children: ReactNode
}

export function Card({ title, accent = 'gray', actions, className = '', children }: Props) {
  return (
    <section className={`bg-gray-900 border border-gray-700 rounded-xl p-5 ${className}`}>
      {(title || actions) && (
        <div className="flex items-center justify-between gap-3 mb-4">
          <h2 className={`${ACCENT_TEXT[accent]} font-mono text-xs tracking-widest uppercase`}>{title}</h2>
          {actions && <div className="flex items-center gap-2">{actions}</div>}
        </div>
      )}
      {children}
    </section>
  )
}
