import { useState, useEffect, lazy, Suspense } from 'react'
import { useLiveMetrics } from './hooks/useLiveMetrics'
import type { BeanGraphData } from './pages/beans/BeansPage'
import { JvmInfo } from './components/JvmInfo'
import { BifrostLoader } from './components/BifrostLoader'
import { DashboardPage } from './pages/dashboard/DashboardPage'
import { apiUrl } from './utils/api'

// the dashboard is the landing page and stays in the main bundle; the other pages are
// split into their own chunks (BeansPage pulls in @xyflow/react) and load on first visit
const BeansPage       = lazy(() => import('./pages/beans/BeansPage').then(m => ({ default: m.BeansPage })))
const DockerPage      = lazy(() => import('./pages/docker/DockerPage').then(m => ({ default: m.DockerPage })))
const TracePage       = lazy(() => import('./pages/trace/TracePage').then(m => ({ default: m.TracePage })))
const ConnectionsPage = lazy(() => import('./pages/connections/ConnectionsPage').then(m => ({ default: m.ConnectionsPage })))
const ThreadDumpPage  = lazy(() => import('./pages/threads/ThreadDumpPage').then(m => ({ default: m.ThreadDumpPage })))

function PageLoading() {
  return (
    <div className="flex items-center justify-center h-64">
      <p className="font-mono text-xs text-gray-600 tracking-widest uppercase animate-pulse">loading…</p>
    </div>
  )
}

function PageMessage({ text }: { text: string }) {
  return (
    <div className="flex items-center justify-center h-64">
      <p className="font-mono text-xs text-gray-600 tracking-widest uppercase">{text}</p>
    </div>
  )
}

type Page = 'dashboard' | 'docker' | 'beans' | 'trace' | 'conns' | 'threads'

export function App() {
  const { metrics, history, connected, settled } = useLiveMetrics()
  const [beanGraph, setBeanGraph] = useState<BeanGraphData | null>(null)
  const [beanGraphError, setBeanGraphError] = useState(false)
  const [page, setPage] = useState<Page>('dashboard')
  const [hoveredPage, setHoveredPage] = useState<string | null>(null)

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
      <div className="max-w-5xl mx-auto">
        <h1 className="text-white font-mono text-2xl tracking-widest mb-8 flex items-center gap-3">
          HEIMDALL{' '}
          {connected
            ? <span className="text-green-400 text-sm">● live</span>
            : <span className="text-red-400 text-sm">● offline</span>}
          {metrics && <JvmInfo data={metrics.jvmInfo} />}
        </h1>
        <div className="flex gap-2 mb-2">
          {(['dashboard', 'docker', 'beans', 'trace', 'conns', 'threads'] as const satisfies readonly Page[]).map(p => (
            <button
              key={p}
              onClick={() => setPage(p)}
              onMouseEnter={() => setHoveredPage(p)}
              onMouseLeave={() => setHoveredPage(null)}
              className="font-mono text-xs tracking-widest uppercase px-3 py-1.5 rounded border transition-all"
              style={{
                borderColor: page === p ? '#00e5a0' : hoveredPage === p ? '#334155' : '#1e2433',
                color: page === p ? '#00e5a0' : hoveredPage === p ? '#94a3b8' : '#64748b',
                background: page === p ? 'rgba(0,229,160,0.06)' : hoveredPage === p ? 'rgba(255,255,255,0.05)' : 'transparent'
              }}
            >
              {p}
            </button>
          ))}
        </div>
        {page === 'dashboard' && (metrics
          ? <DashboardPage metrics={metrics} history={history} />
          : <PageMessage text={connected ? 'waiting for the first metrics…' : 'backend not reachable — retrying'} />)}
        <Suspense fallback={<PageLoading />}>
          {page === 'docker' && <DockerPage />}
          {page === 'beans' && (beanGraph
            ? <BeansPage data={beanGraph} />
            : beanGraphError
              ? <PageMessage text="could not load the bean graph — retrying" />
              : <PageLoading />)}
          {page === 'trace' && <TracePage />}
          {page === 'conns' && <ConnectionsPage />}
          {page === 'threads' && <ThreadDumpPage />}
        </Suspense>
      </div>
    </div>
  )
}