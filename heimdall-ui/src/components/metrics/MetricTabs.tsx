import { MetricKey, METRIC_KEYS, METRIC_TABS } from './metricTabs'

const IDLE = 'border-gray-700 text-gray-500 hover:border-gray-500 hover:text-gray-300 hover:bg-white/5'

interface Props {
  selected: MetricKey
  onSelect: (key: MetricKey) => void
}

export function MetricTabs({ selected, onSelect }: Props) {
  return (
    <>
      {METRIC_KEYS.map(key => (
        <button
          key={key}
          type="button"
          onClick={() => onSelect(key)}
          aria-pressed={selected === key}
          className={`border rounded-md px-3 py-1.5 font-mono text-xs tracking-widest uppercase transition-all ${selected === key ? METRIC_TABS[key].activeClass : IDLE}`}
        >
          {METRIC_TABS[key].label}
        </button>
      ))}
    </>
  )
}
