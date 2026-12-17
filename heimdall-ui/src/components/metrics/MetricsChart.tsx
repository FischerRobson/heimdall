import { useState } from 'react'
import { useEvents } from '../../hooks/useEvents'
import { useMinuteHistory } from '../../hooks/useMinuteHistory'
import { SnapshotEntry } from '../../types/metrics'
import { placeMarkers } from '../../utils/markers'
import { SeriesChart } from '../SeriesChart'
import { Button } from '../ui/Button'
import { chartPoints, firstLabel, Range } from './chartData'
import { MarkerList } from './MarkerList'
import { exportHistory, ExportFormat } from './metricsExport'
import { MetricKey, METRIC_TABS } from './metricTabs'
import { MetricTabs } from './MetricTabs'
import { RangeToggle } from './RangeToggle'
import { SubStats } from './SubStats'

const FORMATS: ExportFormat[] = ['csv', 'json']

interface Props {
  history: SnapshotEntry[]
}

export function MetricsChart({ history }: Props) {
  const [selected, setSelected] = useState<MetricKey>('memory')
  const [range, setRange] = useState<Range>('3m')
  const hourly = range === '1h'
  const loaded = useMinuteHistory(hourly)
  const minutes = loaded ?? []
  const events = useEvents()

  const tab = METRIC_TABS[selected]
  const points = chartPoints(range, selected, history, minutes)
  const markers = placeMarkers(points, events)
  const latest = history[history.length - 1]?.metrics

  return (
    <div className="bg-gray-900 border border-gray-700 rounded-xl p-5 col-span-2">
      <div className="flex gap-2 flex-wrap mb-5">
        <MetricTabs selected={selected} onSelect={setSelected} />
        <div className="ml-auto flex gap-2">
          <RangeToggle value={range} onChange={setRange} />
          {FORMATS.map(format => (
            <Button
              key={format}
              size="sm"
              disabled={history.length === 0}
              onClick={() => exportHistory(format, history)}
              title={`export the last ${history.length} snapshots as ${format.toUpperCase()}`}
            >
              {format}
            </Button>
          ))}
        </div>
      </div>

      {latest && (
        <div className="flex items-baseline gap-3 mb-4">
          <span className="text-white font-mono text-4xl">{tab.value(latest)}</span>
          <span className="text-gray-500 font-mono text-sm">{tab.unit}</span>
          <span className="font-mono text-xs ml-auto" style={{ color: tab.color }}>{tab.sub(latest)}</span>
        </div>
      )}

      <SeriesChart data={points} color={tab.color} id={selected} name={hourly ? 'avg' : tab.label} showMax={hourly} markers={markers} />

      <div className="flex justify-between mt-1 mb-4 text-gray-600 font-mono text-xs">
        <span>{firstLabel(range, history, minutes)}</span>
        {hourly && selected === 'gc' && <span>GC time per minute, ms</span>}
        {hourly && loaded && loaded.length < 2 && <span>one point per minute — more appear as the minutes go by</span>}
        <span>now</span>
      </div>

      <MarkerList markers={markers} />
      {latest && <SubStats stats={tab.stats(latest)} />}
    </div>
  )
}
