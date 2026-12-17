import { MeterInfo } from '../../../types/appmetrics'
import { meterKey } from '../series'

interface Props {
  meters: MeterInfo[]
  isWatched: (meter: MeterInfo) => boolean
  full: boolean
  onToggle: (meter: MeterInfo) => void
}

function tagsOf(meter: MeterInfo) {
  return Object.entries(meter.tags).map(([key, value]) => `${key}=${value}`).join(' ')
}

export function MeterList({ meters, isWatched, full, onToggle }: Props) {
  return (
    <ul className="max-h-[34rem] overflow-y-auto font-mono text-xs">
      {meters.length === 0 && <li className="text-gray-600 py-2">no meters match</li>}
      {meters.map(meter => {
        const on = isWatched(meter)
        return (
          <li key={meterKey(meter)}>
            <button
              type="button"
              onClick={() => onToggle(meter)}
              aria-pressed={on}
              disabled={!on && full}
              title={meter.description ?? undefined}
              className={`w-full text-left px-2 py-1 rounded border-t border-gray-800/70 hover:bg-white/5 disabled:opacity-40 ${on ? 'text-green-400' : 'text-gray-300'}`}
            >
              <span>{meter.name}</span>
              <span className="text-gray-600"> {meter.type}</span>
              {Object.keys(meter.tags).length > 0 && <div className="text-gray-600 truncate">{tagsOf(meter)}</div>}
            </button>
          </li>
        )
      })}
    </ul>
  )
}
