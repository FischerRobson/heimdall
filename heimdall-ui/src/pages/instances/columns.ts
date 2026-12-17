import { InstanceSummary } from '../../types/hub'

export interface MetricColumn {
  label: string
  title: string
  value: (instance: InstanceSummary) => number | null
  format: (value: number) => string
}

const percent = (value: number) => `${value}%`

export const METRIC_COLUMNS: MetricColumn[] = [
  { label: 'heap', title: 'heap used, % of max', value: i => i.heapPct, format: percent },
  { label: 'cpu', title: 'process CPU', value: i => i.cpuPct, format: percent },
  { label: 'req/s', title: 'requests per second, last minute', value: i => i.requestsPerSecond, format: String },
  { label: 'worst p95', title: "the slowest endpoint's p95", value: i => i.worstP95Ms, format: v => `${v} ms` },
  { label: '5xx', title: '5xx share of the last minute', value: i => i.errorRatePct, format: percent },
  { label: 'alerts', title: 'alerts firing', value: i => i.firingAlerts, format: String },
]

export const STATUS_COLORS: Record<string, string> = {
  up: 'text-green-400',
  unauthorized: 'text-amber-400',
}
