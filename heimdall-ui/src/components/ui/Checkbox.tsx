import { ReactNode } from 'react'

interface Props {
  checked: boolean
  onChange: (checked: boolean) => void
  children: ReactNode
  className?: string
}

export function Checkbox({ checked, onChange, children, className = '' }: Props) {
  return (
    <label className={`flex items-center gap-1.5 font-mono text-xs text-gray-500 ${className}`}>
      <input type="checkbox" checked={checked} onChange={e => onChange(e.target.checked)} />
      {children}
    </label>
  )
}
