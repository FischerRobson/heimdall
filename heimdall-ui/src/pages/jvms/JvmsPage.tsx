import { useCallback, useEffect, useState } from 'react'
import { apiUrl } from '../../utils/api'
import { useFeature } from '../../hooks/useFeatures'
import { EmptyState, ErrorState, LoadingState } from '../../components/PageState'

interface LocalJvm { pid: string, name: string, current: string }
interface Source { name: string, connected: boolean, pid?: number, vmName?: string, dashboardUrl?: string, error?: string }

/** heimdall-standalone / Heimdall Desktop: pick the JVM on this machine to watch. */
export function JvmsPage({ onConnected }: { onConnected: () => void }) {
  const [jvms, setJvms] = useState<LocalJvm[] | null>(null)
  const [source, setSource] = useState<Source | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [busy, setBusy] = useState<string | null>(null)
  const admin = useFeature('admin')

  const load = useCallback(() => {
    Promise.all([
      fetch(apiUrl('api/standalone/jvms')).then(res => (res.ok ? res.json() : Promise.reject(new Error(`HTTP ${res.status}`)))),
      fetch(apiUrl('api/source')).then(res => (res.ok ? res.json() : null)),
    ])
      .then(([list, src]) => {
        setJvms(list)
        setSource(src)
        setError(null)
      })
      .catch(err => setError(err.message))
  }, [])

  useEffect(() => {
    load()
    const interval = setInterval(load, 5000)
    return () => clearInterval(interval)
  }, [load])

  const choose = (pid: string) => {
    setBusy(pid)
    fetch(apiUrl('api/standalone/jvms'), {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ pid }),
    })
      .then(async res => {
        if (!res.ok) throw new Error((await res.json().catch(() => null))?.message ?? `HTTP ${res.status}`)
        load()
        onConnected()
      })
      .catch(err => setError(err.message))
      .finally(() => setBusy(null))
  }

  if (error && !jvms) return <div className="p-6"><ErrorState text="could not list the JVMs" detail={error} onRetry={load} /></div>
  if (!jvms) return <div className="p-6"><LoadingState /></div>

  return (
    <div className="p-6 max-w-3xl">
      <h2 className="font-mono text-xs tracking-widest uppercase text-gray-500 mb-3">JVMs on this machine</h2>
      {source && (
        <div className="font-mono text-xs mb-4 text-gray-400">
          watching <span className="text-gray-200">{source.name}</span>
          {source.connected ? <span className="text-green-400"> · connected</span> : <span className="text-amber-400"> · {source.error ?? 'not connected'}</span>}
          {source.dashboardUrl && (
            <div className="mt-2 p-2 rounded border border-sky-800 bg-sky-950/30 text-sky-200">
              This JVM runs Heimdall: its own dashboard has everything (requests, beans, logs…).{' '}
              <a href={source.dashboardUrl} target="_blank" rel="noopener noreferrer" className="underline">open it ↗</a>
            </div>
          )}
        </div>
      )}
      {error && <p className="font-mono text-xs text-rose-400 mb-2" role="alert">{error}</p>}
      {jvms.length === 0
        ? <EmptyState text="no other JVMs" hint="Java processes of this user show up here" />
        : (
          <table className="w-full font-mono text-xs">
            <tbody>
              {jvms.map(j => (
                <tr key={j.pid} className="border-t border-gray-800/70">
                  <td className="py-1.5 pr-3 text-gray-500">{j.pid}</td>
                  <td className="py-1.5 pr-3 text-gray-200 break-all">{j.name}</td>
                  <td className="py-1.5 text-right">
                    {j.current === 'true'
                      ? <span className="text-green-400">watching</span>
                      : admin && (
                        <button
                          onClick={() => choose(j.pid)}
                          disabled={busy !== null}
                          className="px-2 py-0.5 rounded border border-gray-700 text-gray-400 hover:text-gray-100 disabled:opacity-50"
                        >
                          {busy === j.pid ? 'attaching…' : 'watch'}
                        </button>
                      )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
    </div>
  )
}
