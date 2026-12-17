import { EmptyState, ErrorState, LoadingState } from '../../components/PageState'
import { Footnote } from '../../components/ui/Text'
import { useResource } from '../../hooks/useResource'
import { NativeMemory } from '../../types/diagnostics'
import { formatBytes } from '../../utils/format'
import { NativeMemoryRow } from './components/NativeMemoryRow'

export function NativeMemoryTab() {
  const { data: nmt, error, reload } = useResource<NativeMemory>('api/diagnostics/native-memory')

  if (error && !nmt) return <ErrorState text="could not read native memory" detail={error} onRetry={reload} />
  if (!nmt) return <LoadingState />
  if (!nmt.enabled) {
    return (
      <EmptyState
        text="native memory tracking is off"
        hint="start the JVM with -XX:NativeMemoryTracking=summary (about 5% overhead) to see memory by category: heap, classes, threads, code, GC, internal..."
      />
    )
  }

  const max = Math.max(1, ...nmt.categories.map(category => category.reservedBytes))
  return (
    <div>
      <p className="font-mono text-xs text-gray-500 mb-3">
        committed {formatBytes(nmt.committedBytes)} · reserved {formatBytes(nmt.reservedBytes)}
        <button type="button" onClick={reload} className="ml-3 text-gray-500 hover:text-gray-200">refresh</button>
      </p>
      <table className="w-full font-mono text-xs">
        <tbody>
          {nmt.categories.map(category => <NativeMemoryRow key={category.name} category={category} max={max} />)}
        </tbody>
      </table>
      <Footnote className="mt-2">green: committed (in use) · grey: reserved address space · from VM.native_memory summary</Footnote>
    </div>
  )
}
