import { useCallback, useEffect, useState } from 'react'
import { apiUrl } from '../../utils/api'
import { EmptyState, ErrorState, LoadingState } from '../../components/PageState'

interface AuditEntry {
  timestamp: number
  actor: string
  address: string | null
  role: string
  method: string
  path: string
  status: number
}

/** Who did what through Heimdall (also in the application log, category heimdall.audit). */
export function AuditTab() {
  const [entries, setEntries] = useState<AuditEntry[] | null>(null)
  const [error, setError] = useState<string | null>(null)

  const load = useCallback(() => {
    fetch(apiUrl('api/audit'))
      .then(res => (res.ok ? res.json() : Promise.reject(new Error(`HTTP ${res.status}`))))
      .then(setEntries)
      .catch(err => setError(err.message))
  }, [])

  useEffect(() => {
    load()
    const interval = setInterval(load, 5000)
    return () => clearInterval(interval)
  }, [load])

  if (error && !entries) return <ErrorState text="could not load the audit log" detail={error} onRetry={load} />
  if (!entries) return <LoadingState />
  if (entries.length === 0) return <EmptyState text="no actions yet" hint="heap dumps, GCs, log level changes, job and cache actions, logins and refused attempts show up here" />

  return (
    <table className="w-full font-mono text-xs">
      <thead>
        <tr className="text-gray-600 text-left">
          <th className="font-normal py-1">when</th>
          <th className="font-normal py-1">who</th>
          <th className="font-normal py-1">action</th>
          <th className="font-normal py-1 text-right">result</th>
        </tr>
      </thead>
      <tbody>
        {entries.map((e, i) => (
          <tr key={`${e.timestamp}-${i}`} className="border-t border-gray-800/70">
            <td className="py-1 pr-3 text-gray-500">{new Date(e.timestamp).toLocaleString()}</td>
            <td className="py-1 pr-3 text-gray-300">{e.actor} <span className="text-gray-600">· {e.role} · {e.address ?? '?'}</span></td>
            <td className="py-1 pr-3 text-gray-200 break-all">{e.method} {e.path}</td>
            <td className={`py-1 text-right ${e.status >= 400 ? 'text-rose-400' : 'text-green-400'}`}>{e.status}</td>
          </tr>
        ))}
      </tbody>
    </table>
  )
}
