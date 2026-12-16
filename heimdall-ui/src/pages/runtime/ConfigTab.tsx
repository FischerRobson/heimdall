import { useCallback, useEffect, useMemo, useState } from 'react'
import { ConfigProperty, Extension } from '../../types/runtime'
import { apiUrl } from '../../utils/api'
import { CopyButton } from '../../components/CopyButton'
import { ErrorState, LoadingState } from '../../components/PageState'

// sources a host usually doesn't care about: hidden until asked for
const NOISY_SOURCES = /EnvConfigSource|SysPropConfigSource|DefaultValues|BuildTime|RunTime Defaults/i

export function ConfigTab() {
  const [properties, setProperties] = useState<ConfigProperty[] | null>(null)
  const [extensions, setExtensions] = useState<Extension[]>([])
  const [error, setError] = useState<string | null>(null)
  const [filter, setFilter] = useState('')
  const [showAll, setShowAll] = useState(false)

  const load = useCallback(() => {
    fetch(apiUrl('api/config'))
      .then(res => (res.ok ? res.json() : Promise.reject(new Error(`HTTP ${res.status}`))))
      .then((data: { properties: ConfigProperty[], extensions: Extension[] }) => {
        setProperties(data.properties)
        setExtensions(data.extensions)
        setError(null)
      })
      .catch(err => setError(err.message))
  }, [])

  useEffect(load, [load])

  const shown = useMemo(() => {
    const needle = filter.trim().toLowerCase()
    return (properties ?? []).filter(p => (showAll || !NOISY_SOURCES.test(p.source))
      && (!needle || p.name.toLowerCase().includes(needle) || p.value.toLowerCase().includes(needle)))
  }, [properties, filter, showAll])

  if (error && !properties) return <ErrorState text="could not load the configuration" detail={error} onRetry={load} />
  if (!properties) return <LoadingState />

  return (
    <div className="grid grid-cols-3 gap-4">
      <div className="col-span-2">
        <div className="flex flex-wrap items-center gap-2 mb-3">
          <input
            type="text"
            placeholder="filter name or value..."
            aria-label="filter properties"
            value={filter}
            onChange={e => setFilter(e.target.value)}
            className="bg-gray-900 border border-gray-700 rounded-md px-3 py-1.5 font-mono text-xs text-gray-200 outline-none focus:border-gray-500 placeholder-gray-700 w-64"
          />
          <label className="flex items-center gap-1.5 font-mono text-xs text-gray-500">
            <input type="checkbox" checked={showAll} onChange={e => setShowAll(e.target.checked)} />
            include environment, system properties and defaults
          </label>
          <span className="ml-auto font-mono text-xs text-gray-600">{shown.length} of {properties.length}</span>
        </div>
        <div className="max-h-[30rem] overflow-y-auto">
          <table className="w-full font-mono text-xs">
            <tbody>
              {shown.map(p => (
                <tr key={p.name} className="border-t border-gray-800/70 align-top">
                  <td className="py-1 pr-3 text-gray-300 break-all w-2/5">{p.name}</td>
                  <td className={`py-1 pr-3 break-all ${p.masked ? 'text-amber-400/80' : 'text-gray-200'}`}>
                    {p.value}
                    {!p.masked && <CopyButton text={p.value} />}
                  </td>
                  <td className="py-1 text-gray-600 whitespace-nowrap" title={`ordinal ${p.ordinal}`}>
                    {p.source.replace(/ ?\[?source=[^\]]*\]?/, '').slice(0, 40)}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
        <p className="mt-3 font-mono text-gray-600" style={{ fontSize: '10px' }}>
          values whose name looks secret, and credentials inside URLs, are masked (***)
        </p>
      </div>
      <div>
        <h3 className="font-mono text-xs tracking-widest uppercase text-gray-500 mb-2">extensions ({extensions.length})</h3>
        <ul className="font-mono text-xs max-h-[30rem] overflow-y-auto">
          {extensions.map(e => (
            <li key={e.artifact} className="py-1 border-t border-gray-800/70">
              <div className="text-gray-200">{e.name ?? e.artifact.split(':')[1]}</div>
              <div className="text-gray-600 break-all">{e.artifact}</div>
            </li>
          ))}
        </ul>
      </div>
    </div>
  )
}
