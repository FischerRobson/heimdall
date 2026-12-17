import { Range } from './chartData'

const RANGES: { value: Range, title: string }[] = [
  { value: '3m', title: 'every snapshot of the last minutes' },
  { value: '1h', title: 'one point per minute (average, dashed = max)' },
]

interface Props {
  value: Range
  onChange: (range: Range) => void
}

export function RangeToggle({ value, onChange }: Props) {
  return (
    <div className="flex rounded-md border border-gray-700 overflow-hidden" role="group" aria-label="time range">
      {RANGES.map(range => (
        <button
          key={range.value}
          type="button"
          onClick={() => onChange(range.value)}
          aria-pressed={value === range.value}
          title={range.title}
          className={`px-2.5 py-1.5 font-mono text-xs tracking-widest uppercase transition-all ${
            value === range.value ? 'bg-white/10 text-gray-200' : 'text-gray-500 hover:text-gray-300 hover:bg-white/5'
          }`}
        >
          {range.value}
        </button>
      ))}
    </div>
  )
}
