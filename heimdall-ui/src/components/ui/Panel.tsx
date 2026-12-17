import { ReactNode } from 'react'

interface Props {
  label: ReactNode
  aside?: ReactNode
  className?: string
  children: ReactNode
}

export function MicroLabel({ children, className = '' }: { children: ReactNode, className?: string }) {
  return <span className={`font-mono uppercase tracking-widest text-gray-600 text-[9px] ${className}`}>{children}</span>
}

export function Panel({ label, aside, className = '', children }: Props) {
  return (
    <div className={`bg-gray-900 border border-gray-800 rounded-xl p-4 min-w-0 ${className}`}>
      <div className="flex items-center justify-between mb-2">
        <MicroLabel>{label}</MicroLabel>
        {aside}
      </div>
      {children}
    </div>
  )
}
