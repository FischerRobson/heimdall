import { CSSProperties, KeyboardEvent, ReactNode } from 'react'

interface Props {
  open: boolean
  onToggle: () => void
  header: ReactNode
  preview?: ReactNode
  children?: ReactNode
  className?: string
  style?: CSSProperties
  headerClassName?: string
}

export function Chevron({ open }: { open: boolean }) {
  return (
    <span
      aria-hidden
      className="font-mono text-gray-600 shrink-0 transition-transform text-[10px]"
      style={{ transform: open ? 'rotate(180deg)' : 'none' }}
    >
      ▼
    </span>
  )
}

export function Disclosure({ open, onToggle, header, preview, children, className = '', style, headerClassName = 'px-4 py-2.5' }: Props) {
  const onKeyDown = (event: KeyboardEvent) => {
    if (event.target !== event.currentTarget) return
    if (event.key !== 'Enter' && event.key !== ' ') return
    event.preventDefault()
    onToggle()
  }

  return (
    <div className={`border rounded-lg overflow-hidden transition-colors ${className}`} style={style}>
      <div
        role="button"
        tabIndex={0}
        aria-expanded={open}
        onClick={onToggle}
        onKeyDown={onKeyDown}
        className={`flex items-center gap-3 cursor-pointer hover:bg-white/5 transition-colors ${headerClassName}`}
      >
        {header}
        <Chevron open={open} />
      </div>
      {preview}
      {open && children}
    </div>
  )
}
