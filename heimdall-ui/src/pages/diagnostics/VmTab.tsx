import { useCallback, useEffect, useMemo, useState } from 'react'
import { VmInfo } from '../../types/diagnostics'
import { apiUrl } from '../../utils/api'
import { formatBytes } from '../../utils/format'
import { ErrorState, LoadingState } from '../../components/PageState'

// flags worth seeing first when sizing a JVM
const KEY_FLAGS = /^(MaxHeapSize|InitialHeapSize|MaxRAMPercentage|InitialRAMPercentage|MaxRAM|Use\w+GC|MaxGCPauseMillis|ParallelGCThreads|ConcGCThreads|MaxMetaspaceSize|ReservedCodeCacheSize|MaxDirectMemorySize|ActiveProcessorCount|UseContainerSupport|ThreadStackSize|CICompilerCount)$/

export function VmTab() {
  const [vm, setVm] = useState<VmInfo | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [filter, setFilter] = useState('')

  const load = useCallback(() => {
    fetch(apiUrl('api/diagnostics/vm'))
      .then(res => (res.ok ? res.json() : Promise.reject(new Error(`HTTP ${res.status}`))))
      .then(setVm)
      .catch(err => setError(err.message))
  }, [])

  useEffect(load, [load])

  const flags = useMemo(() => {
    const needle = filter.trim().toLowerCase()
    const all = vm?.flags ?? []
    const filtered = needle ? all.filter(f => f.name.toLowerCase().includes(needle)) : all
    return [...filtered].sort((a, b) => Number(KEY_FLAGS.test(b.name)) - Number(KEY_FLAGS.test(a.name)))
  }, [vm, filter])

  if (error && !vm) return <ErrorState text="could not read the JVM setup" detail={error} onRetry={load} />
  if (!vm) return <LoadingState />

  return (
    <div className="grid grid-cols-3 gap-5">
      <div className="col-span-2">
        <input
          type="text"
          placeholder="filter flags..."
          aria-label="filter flags"
          value={filter}
          onChange={e => setFilter(e.target.value)}
          className="bg-gray-900 border border-gray-700 rounded-md px-3 py-1.5 font-mono text-xs text-gray-200 outline-none focus:border-gray-500 placeholder-gray-700 w-56 mb-2"
        />
        <table className="w-full font-mono text-xs">
          <tbody>
            {flags.map(f => (
              <tr key={f.name} className="border-t border-gray-800/70">
                <td className={`py-1 pr-3 ${KEY_FLAGS.test(f.name) ? 'text-green-400' : 'text-gray-300'}`}>{f.name}</td>
                <td className="py-1 text-gray-200 break-all">{flagValue(f.name, f.value)}</td>
              </tr>
            ))}
          </tbody>
        </table>
        <p className="mt-2 font-mono text-gray-600" style={{ fontSize: '10px' }}>
          flags set on the command line or chosen by the JVM (VM.flags) · sizing flags first
        </p>
      </div>
      <div className="font-mono text-xs space-y-3">
        <div>
          <div className="text-gray-500 uppercase tracking-widest mb-1">JVM</div>
          <div className="text-gray-200">{vm.vmName}</div>
          <div className="text-gray-500">{vm.vmVersion}</div>
        </div>
        <div>
          <div className="text-gray-500 uppercase tracking-widest mb-1">Garbage collectors</div>
          {vm.garbageCollectors.map(gc => <div key={gc} className="text-gray-200">{gc}</div>)}
        </div>
        <div>
          <div className="text-gray-500 uppercase tracking-widest mb-1">Sizing</div>
          <div className="text-gray-200">{vm.availableProcessors} processors · max heap {formatBytes(vm.maxHeapBytes)}</div>
        </div>
        <div>
          <div className="text-gray-500 uppercase tracking-widest mb-1">Command line</div>
          {vm.inputArguments == null
            ? <div className="text-gray-600">hidden (heimdall.features.config)</div>
            : vm.inputArguments.length === 0
              ? <div className="text-gray-600">no arguments</div>
              : vm.inputArguments.map((a, i) => <div key={i} className="text-gray-300 break-all">{a}</div>)}
        </div>
      </div>
    </div>
  )
}

function flagValue(name: string, value: string) {
  if (/Size$|^MaxRAM$/.test(name) && /^\d+$/.test(value) && Number(value) >= 1024) {
    return `${formatBytes(Number(value))} (${value})`
  }
  return value
}
