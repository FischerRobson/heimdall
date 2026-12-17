import { SortHeader } from '../../../components/ui/SortHeader'
import { useSort } from '../../../hooks/useSort'
import { EndpointStats } from '../../../types/endpoints'
import { EndpointRow } from './EndpointRow'

type SortKey = 'calls' | 'requestsPerSecond' | 'errorRatePct' | 'clientErrors' | 'avgMs' | 'p50Ms' | 'p95Ms' | 'p99Ms' | 'maxMs' | 'route'

const COLUMNS: { key: Exclude<SortKey, 'route'>, label: string, title: string }[] = [
  { key: 'requestsPerSecond', label: 'req/s', title: 'requests per second, last minute' },
  { key: 'calls', label: 'calls', title: 'since startup or the last reset' },
  { key: 'errorRatePct', label: 'err %', title: '5xx answers, last minute' },
  { key: 'clientErrors', label: '4xx', title: '4xx answers since startup — the caller\'s mistakes, not errors' },
  { key: 'avgMs', label: 'avg', title: 'mean time, ms' },
  { key: 'p50Ms', label: 'p50', title: 'median, ms' },
  { key: 'p95Ms', label: 'p95', title: '95% of requests are faster, ms' },
  { key: 'p99Ms', label: 'p99', title: '99% of requests are faster, ms' },
  { key: 'maxMs', label: 'max', title: 'slowest request, ms' },
]

const ACCESSORS: Record<SortKey, (endpoint: EndpointStats) => string | number> = {
  route: endpoint => endpoint.route,
  calls: endpoint => endpoint.calls,
  requestsPerSecond: endpoint => endpoint.requestsPerSecond,
  errorRatePct: endpoint => endpoint.errorRatePct,
  clientErrors: endpoint => endpoint.clientErrors,
  avgMs: endpoint => endpoint.avgMs,
  p50Ms: endpoint => endpoint.p50Ms,
  p95Ms: endpoint => endpoint.p95Ms,
  p99Ms: endpoint => endpoint.p99Ms,
  maxMs: endpoint => endpoint.maxMs,
}

interface Props {
  endpoints: EndpointStats[]
}

export function EndpointsTable({ endpoints }: Props) {
  const sort = useSort(endpoints, ACCESSORS, { key: 'calls', direction: 'desc' })
  const slowestP95 = Math.max(1, ...endpoints.map(endpoint => endpoint.p95Ms))

  return (
    <div className="overflow-x-auto">
      <table className="w-full font-mono text-xs">
        <thead>
          <tr className="text-gray-600 text-left">
            <SortHeader sortKey="route" sort={sort} align="left" className="py-2 pr-4">endpoint</SortHeader>
            {COLUMNS.map(column => (
              <SortHeader key={column.key} sortKey={column.key} sort={sort} title={column.title}>{column.label}</SortHeader>
            ))}
            <th className="py-2 pl-3 font-normal w-32" />
          </tr>
        </thead>
        <tbody>
          {sort.sorted.map(endpoint => (
            <EndpointRow key={`${endpoint.httpMethod} ${endpoint.route}`} endpoint={endpoint} slowestP95={slowestP95} />
          ))}
        </tbody>
      </table>
      <p className="mt-3 font-mono text-gray-700 text-[10px]">
        percentiles are estimated within 15% · req/s and err % cover the last minute · click a row for its traces
      </p>
    </div>
  )
}
