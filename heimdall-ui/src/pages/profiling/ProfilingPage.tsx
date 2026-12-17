import { EmptyState, ErrorState, LoadingState } from '../../components/PageState'
import { PinnedTable } from './components/PinnedTable'
import { RecordingSection } from './components/RecordingSection'
import { SamplingSection } from './components/SamplingSection'
import { useProfiling } from './useProfiling'

export function ProfilingPage() {
  const { status, tree, pinned, error, load, post, remove } = useProfiling()

  if (error && !status) return <div className="p-6"><ErrorState text="could not load profiling" detail={error} onRetry={load} /></div>
  if (!status || !tree || !pinned) return <div className="p-6"><LoadingState /></div>
  if (!status.sampling.available) {
    return <div className="p-6"><EmptyState text="JFR is not available in this JVM" hint="a native image built without JFR support, for instance" /></div>
  }

  return (
    <div className="p-6 max-w-full space-y-6">
      <SamplingSection
        sampling={status.sampling}
        tree={tree}
        onStart={() => post('api/profiling/sampling/start')}
        onStop={() => post('api/profiling/sampling/stop')}
        onClear={() => remove('api/profiling/sampling')}
      />
      <PinnedTable events={pinned} />
      <RecordingSection
        recording={status.recording}
        onStart={seconds => post(`api/profiling/recording/start?seconds=${seconds}`)}
        onStop={() => post('api/profiling/recording/stop')}
        onDownload={() => setTimeout(load, 1000)}
      />
    </div>
  )
}
