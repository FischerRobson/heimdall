import { useState } from 'react'
import { useFeature } from '../../hooks/useFeatures'
import { VirtualThreadsDump } from '../../types/diagnostics'
import { apiUrl } from '../../utils/api'
import { formatCount } from '../../utils/format'
import { timestampedName } from '../../utils/download'

const button = 'font-mono text-xs tracking-widest uppercase px-3 py-1.5 rounded border transition-all disabled:opacity-50'

/**
 * Full thread dump including virtual threads (the regular dump above only sees platform
 * threads): counts per executor and threads grouped by identical stack.
 */
export function VirtualThreads() {
  // a read-only session (heimdall.auth.read-token) gets no action buttons
  const admin = useFeature('admin')
  const [dump, setDump] = useState<VirtualThreadsDump | null>(null)
  const [running, setRunning] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [open, setOpen] = useState<number | null>(null)

  const capture = () => {
    setRunning(true)
    setError(null)
    fetch(apiUrl('api/diagnostics/virtual-threads'), { method: 'POST' })
      .then(res => (res.ok ? res.json() : Promise.reject(new Error(`HTTP ${res.status}`))))
      .then(setDump)
      .catch(err => setError(err.message))
      .finally(() => setRunning(false))
  }

  const download = () => {
    fetch(apiUrl('api/diagnostics/virtual-threads/download'), { method: 'POST' })
      .then(res => (res.ok ? res.blob() : Promise.reject(new Error(`HTTP ${res.status}`))))
      .then(blob => {
        const url = URL.createObjectURL(blob)
        const a = document.createElement('a')
        a.href = url
        a.download = `${timestampedName('heimdall-threads-full')}.json`
        document.body.appendChild(a)
        a.click()
        a.remove()
        URL.revokeObjectURL(url)
      })
      .catch(err => setError(err.message))
  }

  return (
    <section className="mt-8">
      <div className="flex items-center gap-2 mb-3 flex-wrap">
        <h2 className="font-mono text-xs tracking-widest uppercase text-gray-500 mr-3">Virtual threads</h2>
        {admin && (
          <button onClick={capture} disabled={running} className={`${button} border-green-400 text-green-400 hover:bg-green-400/10`}>
            {running ? 'capturing…' : dump ? 'capture again' : 'capture full dump'}
          </button>
        )}
        {admin && (
          <button onClick={download} className={`${button} border-gray-700 text-gray-400 hover:text-gray-200`}
            title="The whole dump as JSON (same as jcmd Thread.dump_to_file -format=json)">
            download json
          </button>
        )}
        {dump && (
          <span className="font-mono text-xs text-gray-500">
            {formatCount(dump.totalThreads)} threads · <span className="text-sky-400">{formatCount(dump.virtualThreads)} virtual</span>
          </span>
        )}
      </div>
      {error && <p className="font-mono text-xs text-rose-400 mb-2">{error}</p>}
      {!dump && !error && (
        <p className="font-mono text-xs text-gray-600">
          the dump above comes from ThreadMXBean, which doesn&apos;t see virtual threads — capture a full dump to count and group them
        </p>
      )}
      {dump && (
        <div className="grid grid-cols-3 gap-5">
          <div>
            <div className="font-mono text-xs text-gray-500 uppercase tracking-widest mb-1">By executor</div>
            <table className="w-full font-mono text-xs">
              <tbody>
                {dump.containers.map(c => (
                  <tr key={c.name} className="border-t border-gray-800/70">
                    <td className="py-1 pr-2 text-gray-300 break-all">{c.name}</td>
                    <td className="py-1 text-right text-gray-200">{formatCount(c.threads)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <div className="col-span-2">
            <div className="font-mono text-xs text-gray-500 uppercase tracking-widest mb-1">Same stack, grouped</div>
            <ul className="font-mono text-xs max-h-[28rem] overflow-y-auto">
              {dump.stacks.map((g, i) => (
                <li key={i} className="border-t border-gray-800/70 py-1">
                  <button onClick={() => setOpen(open === i ? null : i)} aria-expanded={open === i} className="w-full text-left flex gap-2 hover:bg-white/5 rounded px-1">
                    <span className="text-gray-200 w-14 text-right shrink-0">×{formatCount(g.count)}</span>
                    <span className={`shrink-0 ${g.virtual ? 'text-sky-400' : 'text-gray-500'}`}>{g.virtual ? 'virtual' : 'platform'}</span>
                    <span className="text-gray-300 truncate">{topFrame(g.stack)}</span>
                  </button>
                  {open === i && (
                    <div className="ml-16 mt-1 mb-2">
                      <div className="text-gray-600 mb-1">{g.sampleNames.join(', ')}{g.count > g.sampleNames.length ? ', …' : ''}</div>
                      <pre className="text-gray-500 whitespace-pre-wrap">{g.stack.join('\n') || '(no stack)'}</pre>
                    </div>
                  )}
                </li>
              ))}
            </ul>
          </div>
        </div>
      )}
    </section>
  )
}

// the first frame that is the application's, not the JDK's
function topFrame(stack: string[]) {
  // frames look like "java.base/java.lang.Thread.sleep(...)" or "com.example.Job.run(Job.java:9)"
  return stack.find(f => !/^(java\.base\/|jdk\.[\w.]+\/|java\.|jdk\.|sun\.)/.test(f)) ?? stack[0] ?? '(no stack)'
}
