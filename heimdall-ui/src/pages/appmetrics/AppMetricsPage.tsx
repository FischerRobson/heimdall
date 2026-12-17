import { EmptyState, ErrorState, LoadingState } from '../../components/PageState'
import { Checkbox } from '../../components/ui/Checkbox'
import { SearchInput } from '../../components/ui/SearchInput'
import { SectionTitle } from '../../components/ui/SectionTitle'
import { MeterList } from './components/MeterList'
import { WatchedMeterCard } from './components/WatchedMeterCard'
import { meterKey } from './series'
import { useMeterReadings } from './useMeterReadings'
import { useMeters } from './useMeters'
import { MAX_WATCHED, useWatchedMeters } from './useWatchedMeters'

const COLORS = ['#4ade80', '#38bdf8', '#f59e0b', '#a78bfa', '#f472b6', '#2dd4bf', '#fb7185', '#facc15']

export function AppMetricsPage() {
  const meters = useMeters()
  const { watched, isWatched, full, toggle, setMode } = useWatchedMeters()
  const readings = useMeterReadings(watched.map(entry => entry.meter))

  if (meters.error && !meters.meters) return <div className="p-6"><ErrorState text="could not load the meters" detail={meters.error} onRetry={meters.reload} /></div>
  if (!meters.meters) return <div className="p-6"><LoadingState /></div>
  if (!meters.available) {
    return <div className="p-6"><EmptyState text="no Micrometer registry" hint="add a registry (e.g. quarkus-micrometer-registry-prometheus) to the application" /></div>
  }

  return (
    <div className="p-6 max-w-full grid grid-cols-5 gap-5">
      <div className="col-span-2">
        <SectionTitle as="h2" className="mb-3">Meters</SectionTitle>
        <SearchInput value={meters.filter} onChange={meters.setFilter} placeholder="filter name, tag or description..." label="filter meters" className="w-full mb-2" />
        <div className="flex items-center mb-2">
          <Checkbox checked={meters.showJvm} onChange={meters.setShowJvm}>include jvm.*, process.*, system.*</Checkbox>
          <button type="button" onClick={meters.reload} className="ml-auto font-mono text-xs text-gray-500 hover:text-gray-200">refresh</button>
        </div>
        <MeterList meters={meters.shown} isWatched={isWatched} full={full} onToggle={toggle} />
      </div>
      <div className="col-span-3">
        <SectionTitle as="h2" className="mb-3">Watching <span className="text-gray-600">{watched.length}/{MAX_WATCHED}</span></SectionTitle>
        {watched.length === 0 && <EmptyState text="pick meters on the left to chart them" hint="counters are shown per second, timers as the mean time of the calls in each 3 s interval" />}
        <div className="space-y-4">
          {watched.map((entry, index) => {
            const key = meterKey(entry.meter)
            return (
              <WatchedMeterCard
                key={key}
                watched={entry}
                readings={readings[key] ?? []}
                color={COLORS[index % COLORS.length]}
                chartId={`am-${index}`}
                onModeChange={setMode}
                onRemove={() => toggle(entry.meter)}
              />
            )
          })}
        </div>
      </div>
    </div>
  )
}
