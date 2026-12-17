import { Button } from '../../../components/ui/Button'
import { SearchInput } from '../../../components/ui/SearchInput'
import { ToggleGroup } from '../../../components/ui/ToggleGroup'
import { QUICK_FILTERS, STATUS_CLASSES, StatusClass } from '../traceFilters'
import { TraceFilters } from '../useTraceFilters'

const STATUS_CLASS_STYLES: Record<StatusClass, string> = {
  '2xx': 'border-green-400 text-green-400 bg-green-400/5',
  '3xx': 'border-sky-400 text-sky-400 bg-sky-400/5',
  '4xx': 'border-amber-400 text-amber-400 bg-amber-400/5',
  '5xx': 'border-rose-400 text-rose-400 bg-rose-400/5',
}

interface Props {
  filters: TraceFilters
}

export function TraceFilterBar({ filters }: Props) {
  return (
    <div className="flex flex-wrap items-center gap-2 mb-4">
      <SearchInput value={filters.search} onChange={filters.setSearch} placeholder="search path or method..." />
      <label className="flex items-center gap-1.5 font-mono text-xs text-gray-500" title="only traces slower than this">
        &gt;
        <input
          type="number"
          min={0}
          inputMode="numeric"
          placeholder="ms"
          value={filters.minDuration}
          onChange={e => filters.setMinDuration(e.target.value)}
          aria-label="slower than (ms)"
          className="bg-gray-900 border border-gray-700 rounded-md px-2 py-1.5 font-mono text-xs text-gray-200 outline-none focus:border-gray-500 placeholder-gray-700 w-20"
        />
        ms
      </label>
      <div className="flex gap-1" role="group" aria-label="status classes">
        {STATUS_CLASSES.map(statusClass => {
          const on = filters.statusClasses.has(statusClass)
          return (
            <button
              key={statusClass}
              type="button"
              aria-pressed={on}
              onClick={() => filters.toggleStatusClass(statusClass)}
              className={`font-mono text-xs px-2 py-1.5 rounded border transition-all ${
                on ? STATUS_CLASS_STYLES[statusClass] : 'border-gray-800 text-gray-600 hover:text-gray-400'
              }`}
            >
              {statusClass}
            </button>
          )
        })}
      </div>
      {filters.endpoint && (
        <Button variant="info" size="md" caps={false} onClick={filters.clearScope} title="show all endpoints">
          {filters.endpoint} ✕
        </Button>
      )}
      {filters.ids && (
        <Button variant="danger" size="md" caps={false} onClick={filters.clearScope} title="show all traces">
          {filters.ids.size} traces of one error ✕
        </Button>
      )}
      <ToggleGroup options={QUICK_FILTERS} value={filters.quick} onChange={filters.setQuick} label="quick filters" />
    </div>
  )
}
