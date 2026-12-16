import { useCallback, useEffect, useState } from 'react'
import { NativeMemory } from '../../types/diagnostics'
import { apiUrl } from '../../utils/api'
import { formatBytes } from '../../utils/format'
import { EmptyState, ErrorState, LoadingState } from '../../components/PageState'

export function NativeMemoryTab() {
  const [nmt, setNmt] = useState<NativeMemory | null>(null)
  const [error, setError] = useState<string | null>(null)

  const load = useCallback(() => {
    fetch(apiUrl('api/diagnostics/native-memory'))
      .then(res => (res.ok ? res.json() : Promise.reject(new Error(`HTTP ${res.status}`))))
      .then(setNmt)
      .catch(err => setError(err.message))
  }, [])

  useEffect(load, [load])

  if (error && !nmt) return <ErrorState text="could not read native memory" detail={error} onRetry={load} />
  if (!nmt) return <LoadingState />
  if (!nmt.enabled) {
    return (
      <EmptyState
        text="native memory tracking is off"
        hint="start the JVM with -XX:NativeMemoryTracking=summary (about 5% overhead) to see memory by category: heap, classes, threads, code, GC, internal..."
      />
    )
  }

  const max = Math.max(1, ...nmt.categories.map(c => c.reservedBytes))
  return (
    <div>
      <p className="font-mono text-xs text-gray-500 mb-3">
        committed {formatBytes(nmt.committedBytes)} · reserved {formatBytes(nmt.reservedBytes)}
        <button onClick={load} className="ml-3 text-gray-500 hover:text-gray-200">refresh</button>
      </p>
      <table className="w-full font-mono text-xs">
        <tbody>
          {nmt.categories.map(c => (
            <tr key={c.name} className="border-t border-gray-800/70">
              <td className="py-1 pr-3 text-gray-200 w-40">{c.name}</td>
              <td className="py-1 pr-3 w-1/2">
                <div className="relative h-2.5 bg-gray-800 rounded" title={`reserved ${formatBytes(c.reservedBytes)}`}>
                  <div className="absolute inset-y-0 left-0 bg-gray-600/60 rounded" style={{ width: `${(c.reservedBytes / max) * 100}%` }} />
                  <div className="absolute inset-y-0 left-0 bg-green-400 rounded" style={{ width: `${(c.committedBytes / max) * 100}%` }} />
                </div>
              </td>
              <td className="py-1 pr-3 text-right text-gray-300">{formatBytes(c.committedBytes)}</td>
              <td className="py-1 text-right text-gray-600">{formatBytes(c.reservedBytes)}</td>
            </tr>
          ))}
        </tbody>
      </table>
      <p className="mt-2 font-mono text-gray-600" style={{ fontSize: '10px' }}>
        green: committed (in use) · grey: reserved address space · from VM.native_memory summary
      </p>
    </div>
  )
}
