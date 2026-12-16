import { useState } from 'react'
import { useFeature } from '../../hooks/useFeatures'
import { AlertsResponse, Alert } from '../../types/alerts'
import { EmptyState, LoadingState } from '../../components/PageState'
import { ago } from '../errors/ago'
import { disableNotifications, enableNotifications, notificationsWanted } from '../../hooks/useAlerts'
import { apiUrl } from '../../utils/api'

const STATUS_CLASS: Record<Alert['status'], string> = {
  firing: 'border-rose-500 text-rose-400 bg-rose-400/5',
  pending: 'border-amber-500 text-amber-400 bg-amber-400/5',
  resolved: 'border-gray-700 text-gray-500',
}

function duration(ms: number) {
  if (ms === 0) return 'at once'
  if (ms % 60_000 === 0) return `${ms / 60_000}m`
  return `${Math.round(ms / 1000)}s`
}

export function AlertsPage({ data }: { data: AlertsResponse | null }) {
  // a read-only session (heimdall.auth.read-token) gets no action buttons
  const admin = useFeature('admin')
  const [notify, setNotify] = useState(notificationsWanted)
  const [denied, setDenied] = useState(false)
  const now = Date.now()

  if (!data) return <div className="p-6"><LoadingState /></div>

  const toggleNotify = async () => {
    if (notify) {
      disableNotifications()
      setNotify(false)
      return
    }
    const on = await enableNotifications()
    setNotify(on)
    setDenied(!on)
  }

  return (
    <div className="p-6 max-w-full">
      <div className="flex items-center gap-3 mb-5 flex-wrap">
        <h2 className="font-mono text-xs tracking-widest uppercase text-gray-500">Alerts</h2>
        {!data.enabled && <span className="font-mono text-xs text-amber-400">turned off (heimdall.alert.enabled=false)</span>}
        <span className="font-mono text-xs text-gray-600">
          webhook {data.webhook ? 'configured' : 'not configured (heimdall.alert.webhook.url)'}
        </span>
        <button
          onClick={toggleNotify}
          aria-pressed={notify}
          className="ml-auto font-mono text-xs tracking-widest uppercase px-3 py-1.5 rounded border border-gray-700 text-gray-400 hover:text-gray-200"
          title="a browser notification when an alert fires, while this tab is open"
        >
          {notify ? 'notifications on' : 'notify me'}
        </button>
      </div>
      {denied && <p className="font-mono text-xs text-amber-400 mb-3">the browser didn&apos;t allow notifications</p>}

      <section className="mb-8">
        {data.active.length === 0
          ? <EmptyState text="all clear" hint="nothing above its threshold" />
          : (
            <ul className="space-y-2">
              {data.active.map(a => (
                <li key={a.id} className={`border rounded-lg px-3 py-2 font-mono text-xs flex gap-3 items-baseline ${STATUS_CLASS[a.status]}`}>
                  <span className="uppercase tracking-widest w-16 shrink-0">{a.status}</span>
                  <span className="text-gray-200">{a.message}</span>
                  <span className="ml-auto text-gray-500 shrink-0">
                    {a.status === 'firing' ? `firing ${ago(a.firedAt, now)}` : `above since ${ago(a.startedAt, now)}`}
                  </span>
                </li>
              ))}
            </ul>
          )}
      </section>

      <div className="grid grid-cols-2 gap-6">
        <section>
          <div className="flex items-center mb-2">
            <h3 className="font-mono text-xs tracking-widest uppercase text-gray-500">History</h3>
            {data.history.length > 0 && admin && (
              <button
                onClick={() => fetch(apiUrl('api/alerts/history'), { method: 'DELETE' }).catch(() => {})}
                className="ml-auto font-mono text-xs text-gray-600 hover:text-gray-300"
              >
                clear
              </button>
            )}
          </div>
          {data.history.length === 0
            ? <p className="font-mono text-xs text-gray-600">no alert has fired yet</p>
            : (
              <ul className="font-mono text-xs space-y-1">
                {data.history.map(a => (
                  <li key={`${a.id}-${a.resolvedAt}`} className="border-t border-gray-800/70 pt-1">
                    <div className="text-gray-300">{a.message}</div>
                    <div className="text-gray-600">
                      fired {new Date(a.firedAt).toLocaleString()} · lasted {Math.max(1, Math.round((a.resolvedAt - a.firedAt) / 1000))}s
                    </div>
                  </li>
                ))}
              </ul>
            )}
        </section>
        <section>
          <h3 className="font-mono text-xs tracking-widest uppercase text-gray-500 mb-2">Rules</h3>
          <table className="w-full font-mono text-xs">
            <tbody>
              {data.rules.map(r => (
                <tr key={r.key} className={`border-t border-gray-800/70 ${r.enabled ? '' : 'opacity-40'}`}>
                  <td className="py-1 pr-2 text-gray-300" title={`heimdall.alert.${r.key}.threshold / .for / .enabled`}>{r.key}</td>
                  <td className="py-1 pr-2 text-gray-500">{r.description}</td>
                  <td className="py-1 pr-2 text-right text-gray-200">&gt; {r.threshold}{r.unit === '%' ? '%' : r.unit ? ` ${r.unit}` : ''}</td>
                  <td className="py-1 text-right text-gray-500">{r.enabled ? `for ${duration(r.forMs)}` : 'off'}</td>
                </tr>
              ))}
            </tbody>
          </table>
          <p className="mt-2 font-mono text-gray-600" style={{ fontSize: '10px' }}>
            fires after staying above the threshold for the duration · resolves at 90% of it
          </p>
        </section>
      </div>
    </div>
  )
}
