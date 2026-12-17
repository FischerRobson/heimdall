import { HeimdallTrace } from '../../types/traces'

export const STATUS_CLASSES = ['2xx', '3xx', '4xx', '5xx'] as const
export type StatusClass = typeof STATUS_CLASSES[number]

export const QUICK_FILTERS = ['all', 'GET', 'POST', 'errors'] as const
export type QuickFilter = typeof QUICK_FILTERS[number]

export interface TraceCriteria {
  endpoint: string | null
  ids: Set<string> | null
  minDuration: string
  statusClasses: Set<StatusClass>
  quick: QuickFilter
  search: string
}

export function statusClassOf(status: number): StatusClass {
  if (status >= 500) return '5xx'
  if (status >= 400) return '4xx'
  if (status >= 300) return '3xx'
  return '2xx'
}

function matchesQuick(trace: HeimdallTrace, quick: QuickFilter) {
  if (quick === 'errors') return trace.status >= 400
  if (quick === 'all') return true
  return trace.httpMethod === quick
}

function matchesSearch(trace: HeimdallTrace, search: string) {
  if (!search) return true
  const needle = search.toLowerCase()
  return trace.path.toLowerCase().includes(needle) || trace.httpMethod.toLowerCase().includes(needle)
}

export function matchesTrace(trace: HeimdallTrace, criteria: TraceCriteria): boolean {
  if (criteria.endpoint && `${trace.httpMethod} ${trace.route}` !== criteria.endpoint) return false
  if (criteria.ids && !criteria.ids.has(trace.id)) return false
  const slowerThan = Number(criteria.minDuration)
  if (criteria.minDuration !== '' && !Number.isNaN(slowerThan) && trace.duration < slowerThan) return false
  if (!criteria.statusClasses.has(statusClassOf(trace.status))) return false
  return matchesQuick(trace, criteria.quick) && matchesSearch(trace, criteria.search)
}

export function mergeLive(previous: HeimdallTrace[], incoming: HeimdallTrace[], limit: number): HeimdallTrace[] {
  const fresh = [...incoming].reverse()
  const ids = new Set(fresh.map(trace => trace.id))
  return [...fresh, ...previous.filter(trace => !ids.has(trace.id))].slice(0, Math.max(previous.length, limit))
}
