import { EmptyState, ErrorState, LoadingState } from '../../components/PageState'
import { Button } from '../../components/ui/Button'
import { Page } from '../../components/ui/Page'
import { LiveDot } from '../../components/ui/Text'
import { useSelection } from '../../hooks/useSelection'
import { downloadJson, timestampedName } from '../../utils/download'
import { TraceFilterBar } from './components/TraceFilterBar'
import { TraceRow } from './components/TraceRow'
import { useTraceFilters } from './useTraceFilters'
import { useTraces } from './useTraces'

export function TracePage() {
  const { traces, loaded, error, reload, settings } = useTraces()
  const filters = useTraceFilters(traces)
  const open = useSelection<string>()
  const { filtered } = filters

  const actions = (
    <>
      {settings && settings.sampleRate < 1 && (
        <span className="font-mono text-xs text-gray-600" title="heimdall.tracing.sample-rate: failed and slow requests are always kept; endpoint stats count every request">
          sampling {Math.round(settings.sampleRate * 100)}% · failures and slow always kept
        </span>
      )}
      <Button
        disabled={filtered.length === 0}
        onClick={() => downloadJson(`${timestampedName('heimdall-traces')}.json`, filtered)}
        title="export the traces currently shown (respects search and filters)"
      >
        export json
      </Button>
      <LiveDot>{traces.length} traces</LiveDot>
    </>
  )

  return (
    <Page title="Trace Viewer" actions={actions}>
      <TraceFilterBar filters={filters} />
      <div className="flex flex-col gap-1.5">
        {error && !loaded && <ErrorState text="could not load traces" detail={error} onRetry={reload} />}
        {!loaded && !error && <LoadingState />}
        {loaded && filtered.length === 0 && (
          traces.length === 0
            ? <EmptyState text="no traces yet" hint="requests to the application show up here as they happen" />
            : <EmptyState text="no trace matches the filters" />
        )}
        {filtered.map(trace => (
          <TraceRow
            key={trace.id}
            trace={trace}
            open={open.isSelected(trace.id)}
            onToggle={() => open.toggle(trace.id)}
            otelLink={settings?.otelLink}
          />
        ))}
      </div>
    </Page>
  )
}
