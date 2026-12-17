import { useState } from 'react'
import { scopeColor, tint } from '../beanColors'

interface Props {
  scope: string
  hidden: boolean
  onToggle: () => void
}

export function ScopeChip({ scope, hidden, onToggle }: Props) {
  const [hovered, setHovered] = useState(false)
  const color = scopeColor(scope)
  const background = hidden ? 'transparent' : tint(color, hovered ? 0.16 : 0.08)
  const opacity = hidden ? (hovered ? 0.65 : 0.4) : 1

  return (
    <button
      type="button"
      aria-pressed={!hidden}
      onClick={onToggle}
      onMouseEnter={() => setHovered(true)}
      onMouseLeave={() => setHovered(false)}
      className="border rounded px-2.5 py-1 font-mono text-xs tracking-widest uppercase transition-all"
      style={{ borderColor: color.border, color: hidden ? '#334155' : color.text, background, opacity }}
    >
      {scope.replace('Scoped', '')}
    </button>
  )
}
