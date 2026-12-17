import { ReactNode } from 'react'

interface Props<T extends string> {
  options: readonly T[]
  value: T
  onChange: (value: T) => void
  label: string
  render?: (option: T) => ReactNode
  uppercase?: boolean
}

export function toggleClass(active: boolean, uppercase = true) {
  return `font-mono text-xs px-3 py-1.5 rounded border transition-all ${uppercase ? 'tracking-widest uppercase' : ''} ${
    active
      ? 'border-green-400 text-green-400 bg-green-400/5'
      : 'border-gray-700 text-gray-500 hover:border-gray-500 hover:text-gray-300 hover:bg-white/5'
  }`
}

export function ToggleGroup<T extends string>({ options, value, onChange, label, render, uppercase = true }: Props<T>) {
  return (
    <div className="flex flex-wrap gap-2" role="group" aria-label={label}>
      {options.map(option => (
        <button
          key={option}
          type="button"
          aria-pressed={option === value}
          onClick={() => onChange(option)}
          className={toggleClass(option === value, uppercase)}
        >
          {render ? render(option) : option}
        </button>
      ))}
    </div>
  )
}
