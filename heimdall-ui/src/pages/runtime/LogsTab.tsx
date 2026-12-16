import { useEffect, useMemo, useRef, useState } from 'react'
import { LogEntry } from '../../types/runtime'
import { wsUrl } from '../../utils/api'
import { EmptyState } from '../../components/PageState'

const MAX_ENTRIES = 2000
const LEVELS = ['ERROR', 'WARN', 'INFO', 'DEBUG', 'TRACE'] as const

// JBoss levels: FATAL/ERROR/SEVERE → error, WARN/WARNING → warn, and so on
function normalize(level: string): typeof LEVELS[number] {
  const l = level.toUpperCase()
  if (l === 'FATAL' || l === 'ERROR' || l === 'SEVERE') return 'ERROR'
  if (l.startsWith('WARN')) return 'WARN'
  if (l === 'DEBUG' || l === 'FINE' || l === 'CONFIG') return 'DEBUG'
  if (l === 'TRACE' || l === 'FINER' || l === 'FINEST') return 'TRACE'
  return 'INFO'
}

const LEVEL_COLORS: Record<string, string> = {
  ERROR: 'text-rose-400', WARN: 'text-amber-400', INFO: 'text-sky-400', DEBUG: 'text-gray-400', TRACE: 'text-gray-600',
}

export function LogsTab() {
  const [entries, setEntries] = useState<LogEntry[]>([])
  const [connected, setConnected] = useState(false)
  const [paused, setPaused] = useState(false)
  const [levels, setLevels] = useState<Set<string>>(() => new Set(LEVELS))
  const [text, setText] = useState('')
  const [open, setOpen] = useState<number | null>(null)
  const pausedRef = useRef(paused)
  const buffered = useRef<LogEntry[]>([])
  const bottom = useRef<HTMLDivElement>(null)

  pausedRef.current = paused

  useEffect(() => {
    let socket: WebSocket | null = null
    let timer: ReturnType<typeof setTimeout> | null = null
    let stopped = false
    const connect = () => {
      socket = new WebSocket(wsUrl('ws/logs'))
      socket.onopen = () => setConnected(true)
      socket.onmessage = event => {
        const batch: LogEntry[] = JSON.parse(event.data)
        if (pausedRef.current) {
          buffered.current = [...buffered.current, ...batch].slice(-MAX_ENTRIES)
          return
        }
        setEntries(prev => {
          // the first message is the whole stored log: replace, don't append
          const merged = prev.length && batch.length && batch[0].seq <= prev[prev.length - 1].seq
            ? batch
            : [...prev, ...batch]
          return merged.slice(-MAX_ENTRIES)
        })
      }
      socket.onclose = () => {
        setConnected(false)
        if (!stopped) timer = setTimeout(connect, 3000)
      }
      socket.onerror = () => socket?.close()
    }
    connect()
    return () => {
      stopped = true
      if (timer) clearTimeout(timer)
      socket?.close()
    }
  }, [])

  const resume = () => {
    setEntries(prev => [...prev, ...buffered.current].slice(-MAX_ENTRIES))
    buffered.current = []
    setPaused(false)
  }

  const shown = useMemo(() => {
    const needle = text.trim().toLowerCase()
    return entries.filter(e => levels.has(normalize(e.level))
      && (!needle || e.message?.toLowerCase().includes(needle) || e.logger.toLowerCase().includes(needle)))
  }, [entries, levels, text])

  useEffect(() => {
    if (!paused) bottom.current?.scrollIntoView({ block: 'nearest' })
  }, [shown, paused])

  return (
    <div>
      <div className="flex flex-wrap items-center gap-2 mb-3">
        <input
          type="text"
          placeholder="filter message or logger..."
          aria-label="filter logs"
          value={text}
          onChange={e => setText(e.target.value)}
          className="bg-gray-900 border border-gray-700 rounded-md px-3 py-1.5 font-mono text-xs text-gray-200 outline-none focus:border-gray-500 placeholder-gray-700 w-64"
        />
        {LEVELS.map(level => {
          const on = levels.has(level)
          return (
            <button
              key={level}
              aria-pressed={on}
              onClick={() => setLevels(prev => {
                const next = new Set(prev)
                if (next.has(level)) next.delete(level)
                else next.add(level)
                return next.size === 0 ? new Set(LEVELS) : next
              })}
              className={`font-mono text-xs px-2 py-1.5 rounded border ${on ? `border-gray-600 ${LEVEL_COLORS[level]}` : 'border-gray-800 text-gray-700'}`}
            >
              {level}
            </button>
          )
        })}
        <button
          onClick={() => (paused ? resume() : setPaused(true))}
          className="ml-auto font-mono text-xs tracking-widest uppercase px-3 py-1.5 rounded border border-gray-700 text-gray-400 hover:border-gray-500 hover:text-gray-200"
        >
          {paused ? `resume (${buffered.current.length})` : 'pause'}
        </button>
        <span className={`font-mono text-xs ${connected ? 'text-green-400' : 'text-gray-600'}`}>
          {connected ? '● live' : '○ reconnecting'}
        </span>
      </div>

      {shown.length === 0
        ? <EmptyState text="no log lines" hint="lines appear as the application logs; Heimdall's own logs are not shown" />
        : (
          <div className="bg-gray-950 border border-gray-800 rounded-lg p-2 h-[28rem] overflow-y-auto font-mono text-xs">
            {shown.map(e => (
              <div key={e.seq} className="py-0.5">
                <button
                  onClick={() => setOpen(open === e.seq ? null : e.seq)}
                  className="w-full text-left flex gap-2 hover:bg-white/5 rounded px-1"
                  aria-expanded={e.stackTrace ? open === e.seq : undefined}
                >
                  <span className="text-gray-600 shrink-0">{new Date(e.timestamp).toLocaleTimeString()}</span>
                  <span className={`w-12 shrink-0 ${LEVEL_COLORS[normalize(e.level)]}`}>{normalize(e.level)}</span>
                  <span className="text-gray-500 shrink-0 max-w-[14rem] truncate" title={e.logger}>{e.logger.split('.').pop()}</span>
                  <span className="text-gray-200 break-all">{e.message}{e.stackTrace ? ' ⤵' : ''}</span>
                </button>
                {open === e.seq && e.stackTrace && (
                  <pre className="ml-24 mt-1 mb-2 text-rose-300/80 whitespace-pre-wrap break-all">{e.stackTrace}</pre>
                )}
              </div>
            ))}
            <div ref={bottom} />
          </div>
        )}
    </div>
  )
}
