import { SeriesChart, SeriesPoint } from '../../../components/SeriesChart'
import { clockTime } from '../../../utils/time'
import { Mode, Reading, derive, formatNumber, meterKey, modeLabel, modesFor } from '../series'
import { Watched } from '../useWatchedMeters'

interface Props {
  watched: Watched
  readings: Reading[]
  color: string
  chartId: string
  onModeChange: (key: string, mode: Mode) => void
  onRemove: () => void
}

export function WatchedMeterCard({ watched, readings, color, chartId, onModeChange, onRemove }: Props) {
  const { meter, mode } = watched
  const key = meterKey(meter)
  const modes = modesFor(meter.type)
  const label = modeLabel(mode, meter)
  const data: SeriesPoint[] = readings.map((reading, index) => ({
    time: clockTime(reading.t),
    value: derive(meter.type, mode, reading, readings[index - 1]),
  }))
  const points = data.filter(point => point.value != null)
  const last = points[points.length - 1]?.value

  return (
    <div className="border border-gray-800 rounded-lg p-3">
      <div className="flex items-center gap-2 font-mono text-xs mb-1">
        <span className="text-gray-200 truncate" title={key}>{key}</span>
        <span className="ml-auto text-lg" style={{ color }}>{last != null ? formatNumber(last) : '–'}</span>
      </div>
      <div className="flex items-center gap-2 font-mono text-xs text-gray-500 mb-1">
        {modes.length > 1
          ? (
            <select
              value={mode}
              aria-label={`what to plot of ${key}`}
              onChange={e => onModeChange(key, e.target.value as Mode)}
              className="bg-gray-900 border border-gray-700 rounded px-1 py-0.5 text-gray-300"
            >
              {modes.map(option => <option key={option} value={option}>{modeLabel(option, meter)}</option>)}
            </select>
          )
          : <span>{label}</span>}
        <button type="button" onClick={onRemove} className="ml-auto hover:text-gray-200">remove</button>
      </div>
      {points.length < 2
        ? <div className="h-[90px] flex items-center justify-center text-gray-600 font-mono text-xs">collecting…</div>
        : <SeriesChart data={data} color={color} id={chartId} name={label} height={90} format={formatNumber} />}
    </div>
  )
}
