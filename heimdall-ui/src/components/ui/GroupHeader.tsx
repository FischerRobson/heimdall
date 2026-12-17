import { ReactNode } from 'react'

interface Props {
  title: ReactNode
  count?: ReactNode
  titleClassName?: string
}

export function GroupHeader({ title, count, titleClassName = 'text-gray-500' }: Props) {
  return (
    <div className="flex items-center gap-3 mb-3">
      <span className={`font-mono text-xs tracking-widest uppercase ${titleClassName}`}>{title}</span>
      <div className="flex-1 h-px bg-gray-800" />
      {count && <span className="font-mono text-gray-600 text-[9px]">{count}</span>}
    </div>
  )
}
