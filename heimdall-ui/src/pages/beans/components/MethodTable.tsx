import { MethodStats } from '../../../types/beans'
import { formatMs } from '../../../utils/format'
import { healthColor } from '../beanColors'

interface Props {
  methods: MethodStats[]
}

export function MethodTable({ methods }: Props) {
  return (
    <div className="mt-3 border-t border-gray-800 pt-3">
      <table className="w-full font-mono text-xs">
        <thead>
          <tr className="text-gray-500 text-left">
            <th className="font-normal pb-1">method</th>
            <th className="font-normal pb-1 text-right">calls</th>
            <th className="font-normal pb-1 text-right">err</th>
            <th className="font-normal pb-1 text-right">avg</th>
            <th className="font-normal pb-1 text-right" title="95% of calls are faster">p95</th>
            <th className="font-normal pb-1 text-right">max</th>
          </tr>
        </thead>
        <tbody>
          {methods.map(method => (
            <tr key={method.method} title={method.lastError ? `last error: ${method.lastError}` : undefined}>
              <td className="py-0.5 pr-2 truncate max-w-[140px]" style={{ color: healthColor(method.health).text }}>{method.method}</td>
              <td className="py-0.5 text-right text-gray-300">{method.calls}</td>
              <td className={`py-0.5 text-right ${method.errors > 0 ? 'text-rose-400' : 'text-gray-600'}`}>{method.errors}</td>
              <td className="py-0.5 text-right text-gray-300">{formatMs(method.avgMs)}</td>
              <td className="py-0.5 text-right text-gray-200">{formatMs(method.p95Ms)}</td>
              <td className="py-0.5 text-right text-gray-400">{formatMs(method.maxMs)}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  )
}
