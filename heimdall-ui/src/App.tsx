import { useState, useEffect, useContext, lazy, Suspense } from 'react'
import { useTheme } from './hooks/useTheme'
import { useLiveMetrics } from './hooks/useLiveMetrics'
import type { BeanGraphData } from './pages/beans/BeansPage'
import { useHashPage } from './hooks/useHashPage'
import { LoadingState, ErrorState } from './components/PageState'
import { JvmInfo } from './components/JvmInfo'
import { BifrostLoader } from './components/BifrostLoader'
import { DashboardPage } from './pages/dashboard/DashboardPage'
import { apiUrl } from './utils/api'
import { HubInfo, InstanceSummary, dashboardUrl } from './types/hub'
import { useAlerts } from './hooks/useAlerts'
import { useFeature, FeaturesContext } from './hooks/useFeatures'

// the dashboard is the landing page and stays in the main bundle; the other pages are
// split into their own chunks (BeansPage pulls in @xyflow/react) and load on first visit
const BeansPage       = lazy(() => import('./pages/beans/BeansPage').then(m => ({ default: m.BeansPage })))
const DockerPage      = lazy(() => import('./pages/docker/DockerPage').then(m => ({ default: m.DockerPage })))
const TracePage       = lazy(() => import('./pages/trace/TracePage').then(m => ({ default: m.TracePage })))
const ConnectionsPage = lazy(() => import('./pages/connections/ConnectionsPage').then(m => ({ default: m.ConnectionsPage })))
const EndpointsPage   = lazy(() => import('./pages/endpoints/EndpointsPage').then(m => ({ default: m.EndpointsPage })))
const MemoryPage      = lazy(() => import('./pages/memory/MemoryPage').then(m => ({ default: m.MemoryPage })))
const RuntimePage     = lazy(() => import('./pages/runtime/RuntimePage').then(m => ({ default: m.RuntimePage })))
const DiagnosticsPage = lazy(() => import('./pages/diagnostics/DiagnosticsPage').then(m => ({ default: m.DiagnosticsPage })))
const JvmsPage        = lazy(() => import('./pages/jvms/JvmsPage').then(m => ({ default: m.JvmsPage })))
const InstancesPage   = lazy(() => import('./pages/instances/InstancesPage').then(m => ({ default: m.InstancesPage })))
const KubernetesPage  = lazy(() => import('./pages/kubernetes/KubernetesPage').then(m => ({ default: m.KubernetesPage })))
const ChecksPage      = lazy(() => import('./pages/checks/ChecksPage').then(m => ({ default: m.ChecksPage })))
const DatabasePage    = lazy(() => import('./pages/database/DatabasePage').then(m => ({ default: m.DatabasePage })))
const ErrorsPage      = lazy(() => import('./pages/errors/ErrorsPage').then(m => ({ default: m.ErrorsPage })))
const AlertsPage      = lazy(() => import('./pages/alerts/AlertsPage').then(m => ({ default: m.AlertsPage })))
const AppMetricsPage  = lazy(() => import('./pages/appmetrics/AppMetricsPage').then(m => ({ default: m.AppMetricsPage })))
const ProfilingPage   = lazy(() => import('./pages/profiling/ProfilingPage').then(m => ({ default: m.ProfilingPage })))
const ThreadDumpPage  = lazy(() => import('./pages/threads/ThreadDumpPage').then(m => ({ default: m.ThreadDumpPage })))

type Page = 'dashboard' | 'alerts' | 'runtime' | 'profiling' | 'metrics' | 'diagnostics' | 'errors' | 'database' | 'checks' | 'instances' | 'kubernetes' | 'jvms' | 'memory' | 'docker' | 'beans' | 'trace' | 'endpoints' | 'conns' | 'threads'

// navigation, grouped so it still scans once more pages arrive
const NAV: readonly { group: string, pages: readonly Page[] }[] = [
  { group: 'overview', pages: ['jvms', 'dashboard', 'alerts'] },
  { group: 'jvm', pages: ['memory', 'threads', 'diagnostics', 'profiling'] },
  { group: 'app', pages: ['endpoints', 'trace', 'errors', 'database', 'checks', 'beans', 'conns', 'metrics', 'runtime'] },
  { group: 'infra', pages: ['instances', 'kubernetes', 'docker'] },
]
const PAGES: readonly Page[] = NAV.flatMap(g => g.pages)
// pages that need Heimdall inside the JVM (hidden in heimdall-standalone)
const AGENT_PAGES: readonly Page[] = ['endpoints', 'trace', 'errors', 'database', 'checks', 'beans', 'conns', 'metrics', 'runtime', 'profiling', 'docker']

export function App() {
  const { metrics, history, connected, settled } = useLiveMetrics()
  const [beanGraph, setBeanGraph] = useState<BeanGraphData | null>(null)
  const [beanGraphError, setBeanGraphError] = useState(false)
  const [page, setPage] = useHashPage(PAGES, 'dashboard')
  const [hoveredPage, setHoveredPage] = useState<string | null>(null)
  const jfr = useFeature('jfr')
  const alerts = useAlerts()
  const admin = useFeature('admin')
  // a backend can switch a whole page off (the Spring starter has no connections page, say)
  const featureFlags = useContext(FeaturesContext)
  const [theme, toggleTheme] = useTheme()
  // false in heimdall-standalone: Heimdall reads another JVM over JMX, so what can only be
  // seen from inside (requests, beans, logs, the app's metrics) is not there
  const agent = useFeature('agent')
  const [sourceName, setSourceName] = useState<string | null>(null)
  const [sourceTick, setSourceTick] = useState(0)
  useEffect(() => {
    if (agent) return
    fetch(apiUrl('api/source')).then(res => (res.ok ? res.json() : null))
      .then(source => {
        setSourceName(source ? `${source.name}${source.connected ? '' : ' · unreachable'}` : null)
        // nothing to show yet: start on the list of JVMs
        if (source && !source.connected && page === 'dashboard') setPage('jvms')
      })
      .catch(() => {})
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [agent, sourceTick])
  // the database page needs the optional heimdall-hibernate module
  const [hasDatabase, setHasDatabase] = useState(false)
  // and the health checks page, heimdall-health
  const [hasChecks, setHasChecks] = useState(false)
  // the hub (heimdall.hub.instances / heimdall-kubernetes) and the Kubernetes page
  const [hasKubernetes, setHasKubernetes] = useState(false)
  const [instances, setInstances] = useState<InstanceSummary[]>([])
  useEffect(() => {
    fetch(apiUrl('api/database')).then(res => setHasDatabase(res.ok)).catch(() => setHasDatabase(false))
    fetch(apiUrl('api/checks')).then(res => setHasChecks(res.ok)).catch(() => setHasChecks(false))
    fetch(apiUrl('api/kubernetes/pods')).then(res => setHasKubernetes(res.ok)).catch(() => setHasKubernetes(false))
    fetch(apiUrl('api/hub')).then(res => (res.ok ? res.json() : null))
      .then((hub: HubInfo | null) => setInstances(hub?.enabled ? hub.instances : []))
      .catch(() => setInstances([]))
  }, [])
  const firing = alerts?.active.filter(a => a.status === 'firing').length ?? 0

  // the bean graph doesn't change at runtime — load it once, retrying until it works
  useEffect(() => {
    if (beanGraph) return
    let stopped = false

    const load = () => {
      fetch(apiUrl('api/beans/graph'))
        .then(res => {
          if (!res.ok) throw new Error(`HTTP ${res.status}`)
          return res.json()
        })
        .then(data => {
          if (stopped) return
          setBeanGraph(data)
          setBeanGraphError(false)
        })
        .catch(() => { if (!stopped) setBeanGraphError(true) })
    }

    load()
    const interval = setInterval(load, 5000)
    return () => {
      stopped = true
      clearInterval(interval)
    }
  }, [beanGraph])

  // loader only until the first connection attempt settles — if the backend is down
  // from the start, show the layout with "offline" instead of loading forever
  if (!metrics && !settled) return <BifrostLoader />

  return (
    <div className="min-h-screen bg-gray-950 p-6">
      {settled && !connected && (
        // pages keep their last data; this says it is not live anymore
        <div role="status" className="fixed top-0 inset-x-0 z-50 bg-rose-950/90 border-b border-rose-800 text-rose-300 font-mono text-xs text-center py-1.5">
          connection to the application lost — reconnecting… the data shown is from before
        </div>
      )}
      <div className="max-w-5xl mx-auto">
        <h1 className="text-white font-mono text-2xl tracking-widest mb-8 flex items-center gap-3">
          HEIMDALL{' '}
          {connected
            ? <span className="text-green-400 text-sm">● live</span>
            : <span className="text-red-400 text-sm">● offline</span>}
          {firing > 0 && (
            <button
              onClick={() => setPage('alerts')}
              className="font-mono text-xs tracking-normal px-2 py-0.5 rounded border border-rose-500 text-rose-400 bg-rose-400/10 hover:bg-rose-400/20"
              title={alerts?.active.filter(a => a.status === 'firing').map(a => a.message).join('\n')}
            >
              {firing} alert{firing > 1 ? 's' : ''} firing
            </button>
          )}
          {instances.length > 0 && (
            // another instance's own dashboard, in a new tab
            <select
              aria-label="open another instance"
              value=""
              onChange={e => {
                const target = instances.find(i => i.name === e.target.value)
                if (target) window.open(dashboardUrl(target), '_blank', 'noopener,noreferrer')
              }}
              className="font-mono text-xs tracking-normal bg-gray-900 border border-gray-700 text-gray-400 rounded px-1 py-0.5"
            >
              <option value="">instances ({instances.length})…</option>
              {instances.map(i => <option key={i.name} value={i.name}>{i.name} · {i.status}</option>)}
            </select>
          )}
          {!agent && sourceName && (
            <span className="font-mono text-xs tracking-normal px-2 py-0.5 rounded border border-sky-700 text-sky-300" title="heimdall-standalone: this JVM is read over JMX">
              remote · {sourceName}
            </span>
          )}
          {!admin && (
            <span className="font-mono text-xs tracking-normal px-2 py-0.5 rounded border border-gray-700 text-gray-500" title="logged in with heimdall.auth.read-token: no actions">
              read-only
            </span>
          )}
          {admin && (
            // a plain link: the browser streams the zip to disk; a new tab shows an error as text
            <a
              href={apiUrl('api/incident')}
              target="_blank"
              rel="noopener noreferrer"
              title="download everything Heimdall knows right now (metrics, threads, traces, errors, alerts, events, logs and config when on) as one zip"
              className="font-mono text-xs tracking-normal px-2 py-0.5 rounded border border-gray-700 text-gray-400 hover:border-amber-400 hover:text-amber-400"
            >
              incident bundle
            </a>
          )}
          <button
            onClick={toggleTheme}
            aria-label={theme === 'light' ? 'switch to the dark theme' : 'switch to the light theme'}
            title={theme === 'light' ? 'dark theme' : 'light theme'}
            className="font-mono text-xs tracking-normal px-2 py-0.5 rounded border border-gray-700 text-gray-400 hover:border-green-400 hover:text-green-400"
          >
            {theme === 'light' ? 'dark' : 'light'}
          </button>
          {metrics && <JvmInfo data={metrics.jvmInfo} />}
        </h1>
        <nav className="flex flex-wrap items-end gap-x-4 gap-y-2 mb-2">
          {NAV.map(({ group, pages }) => (
            <div key={group} className="flex flex-col gap-1">
              <span className="font-mono text-gray-700 tracking-widest uppercase" style={{ fontSize: '9px' }}>{group}</span>
              <div className="flex gap-2">
                {pages.filter(p => featureFlags[`page.${p}`] !== false && (p !== 'profiling' || jfr) && (p !== 'database' || hasDatabase) && (p !== 'checks' || hasChecks) && (p !== 'instances' || instances.length > 0) && (p !== 'kubernetes' || hasKubernetes) && (agent || !AGENT_PAGES.includes(p)) && (p !== 'jvms' || !agent)).map(p => (
                  <button
                    key={p}
                    onClick={() => setPage(p)}
                    onMouseEnter={() => setHoveredPage(p)}
                    onMouseLeave={() => setHoveredPage(null)}
                    aria-current={page === p ? 'page' : undefined}
                    className="font-mono text-xs tracking-widest uppercase px-3 py-1.5 rounded border transition-all"
                    style={{
                      borderColor: page === p ? 'var(--hm-accent)' : hoveredPage === p ? '#334155' : 'var(--hm-line)',
                      color: page === p ? 'var(--hm-accent)' : hoveredPage === p ? '#94a3b8' : '#64748b',
                      background: page === p ? 'color-mix(in srgb, var(--hm-accent) 7%, transparent)' : hoveredPage === p ? 'color-mix(in srgb, var(--hm-accent) 4%, transparent)' : 'transparent'
                    }}
                  >
                    {p}
                  </button>
                ))}
              </div>
            </div>
          ))}
        </nav>
        {page === 'dashboard' && (metrics
          ? <DashboardPage metrics={metrics} history={history} />
          : (connected ? <LoadingState text="waiting for the first metrics…" /> : <ErrorState text="backend not reachable — retrying" />))}
        <Suspense fallback={<LoadingState />}>
          {page === 'docker' && <DockerPage />}
          {page === 'beans' && (beanGraph
            ? <BeansPage data={beanGraph} />
            : beanGraphError
              ? <ErrorState text="could not load the bean graph — retrying" />
              : <LoadingState />)}
          {page === 'trace' && <TracePage />}
          {page === 'endpoints' && <EndpointsPage />}
          {page === 'errors' && <ErrorsPage />}
          {page === 'database' && <DatabasePage />}
          {page === 'checks' && <ChecksPage />}
          {page === 'instances' && <InstancesPage />}
          {page === 'jvms' && <JvmsPage onConnected={() => setSourceTick(t => t + 1)} />}
          {page === 'kubernetes' && <KubernetesPage />}
          {page === 'alerts' && <AlertsPage data={alerts} />}
          {page === 'conns' && <ConnectionsPage />}
          {page === 'threads' && <ThreadDumpPage topThreads={metrics?.topThreads} />}
          {page === 'memory' && <MemoryPage metrics={metrics} />}
          {page === 'runtime' && <RuntimePage />}
          {page === 'metrics' && <AppMetricsPage />}
          {page === 'diagnostics' && <DiagnosticsPage />}
          {page === 'profiling' && jfr && <ProfilingPage />}
        </Suspense>
      </div>
    </div>
  )
}