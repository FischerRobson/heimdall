import { ThreadCpu } from '../types/metrics'

const STATE_COLORS: Record<string, string> = {
  RUNNABLE: 'text-green-400', BLOCKED: 'text-rose-400', WAITING: 'text-sky-400', TIMED_WAITING: 'text-amber-400',
}

/** The threads that used the most CPU since the previous snapshot. */
export function TopThreads({ threads }: { threads: ThreadCpu[] | null | undefined }) {
  return (
    <div className="bg-gray-900 border border-gray-700 rounded-xl p-5 mb-4">
      <h2 className="text-purple-400 font-mono text-xs tracking-widest uppercase mb-3">Top CPU threads · live</h2>
      {!threads || threads.length === 0
        ? <p className="font-mono text-xs text-gray-600">no thread used measurable CPU in the last interval</p>
        : (
          <table className="w-full font-mono text-xs">
            <tbody>
              {threads.map(t => (
                <tr key={t.id} className="border-t border-gray-800/70 first:border-t-0">
                  <td className="py-1 pr-3 text-gray-200 truncate max-w-[280px]" title={t.name}>{t.name}</td>
                  <td className={`py-1 pr-3 ${STATE_COLORS[t.state] ?? 'text-gray-500'}`}>{t.state}</td>
                  <td className="py-1 w-40">
                    <div className="h-1.5 rounded bg-gray-800">
                      <div className="h-1.5 rounded bg-purple-400" style={{ width: `${Math.min(100, t.cpuPercent)}%` }} />
                    </div>
                  </td>
                  <td className="py-1 pl-3 text-right text-gray-300 w-16">{t.cpuPercent.toFixed(1)}%</td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
    </div>
  )
}
