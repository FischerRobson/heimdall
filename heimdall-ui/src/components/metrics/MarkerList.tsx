import { ChartMarker, MARKER_COLORS } from '../../utils/markers'
import { clockTime } from '../../utils/time'

interface Props {
  markers: ChartMarker[]
}

export function MarkerList({ markers }: Props) {
  if (markers.length === 0) return null
  return (
    <ul className="mb-4 -mt-2 font-mono space-y-0.5 text-[10px]" aria-label="events on the chart">
      {markers.slice(-4).reverse().map(marker => (
        <li key={`${marker.type}-${marker.timestamp}`} className="flex gap-2 text-gray-500">
          <span style={{ color: MARKER_COLORS[marker.type] ?? '#94a3b8' }}>┆ {marker.type}</span>
          <span className="text-gray-600">{clockTime(marker.timestamp)}</span>
          <span className="truncate">{marker.message}</span>
        </li>
      ))}
    </ul>
  )
}
