import { HttpMethod } from '../../../components/http/HttpMethod'
import { openPage } from '../../../hooks/useHashPage'
import { EndpointStats } from '../../../types/endpoints'
import { latencyTone } from '../../../utils/colors'
import { formatLatency } from '../../../utils/format'

interface Props {
  endpoint: EndpointStats
  slowestP95: number
}

export function EndpointRow({ endpoint, slowestP95 }: Props) {
  const key = `${endpoint.httpMethod} ${endpoint.route}`

  return (
    <tr
      onClick={() => openPage('trace', { endpoint: key })}
      title="show this endpoint's recent traces"
      className="border-t border-gray-800/70 hover:bg-white/5 cursor-pointer"
    >
      <td className="py-2 pr-4 whitespace-nowrap">
        <HttpMethod method={endpoint.httpMethod} className="mr-2 font-normal" />
        <span className="text-gray-200">{endpoint.route}</span>
      </td>
      <td className="py-2 px-2 text-right text-gray-300">{endpoint.requestsPerSecond.toFixed(2)}</td>
      <td className="py-2 px-2 text-right text-gray-400">{endpoint.calls}</td>
      <td className={`py-2 px-2 text-right ${endpoint.errorRatePct > 0 ? 'text-rose-400' : 'text-gray-600'}`}>{endpoint.errorRatePct.toFixed(1)}</td>
      <td className={`py-2 px-2 text-right ${endpoint.clientErrors > 0 ? 'text-amber-400' : 'text-gray-600'}`}>{endpoint.clientErrors}</td>
      <td className="py-2 px-2 text-right text-gray-400">{formatLatency(endpoint.avgMs)}</td>
      <td className="py-2 px-2 text-right text-gray-300">{formatLatency(endpoint.p50Ms)}</td>
      <td className="py-2 px-2 text-right text-gray-200">{formatLatency(endpoint.p95Ms)}</td>
      <td className="py-2 px-2 text-right text-gray-300">{formatLatency(endpoint.p99Ms)}</td>
      <td className="py-2 px-2 text-right text-gray-500">{formatLatency(endpoint.maxMs)}</td>
      <td className="py-2 pl-3">
        <div className="h-1.5 rounded bg-gray-800" title={`p95 ${formatLatency(endpoint.p95Ms)} ms`}>
          <div className={`h-1.5 rounded ${latencyTone(endpoint.p95Ms).bg}`} style={{ width: `${(endpoint.p95Ms / slowestP95) * 100}%` }} />
        </div>
      </td>
    </tr>
  )
}
