import { EmptyState, ErrorState } from '../../components/PageState'
import { Button } from '../../components/ui/Button'
import { Checkbox } from '../../components/ui/Checkbox'
import { SearchInput } from '../../components/ui/SearchInput'
import { Footnote } from '../../components/ui/Text'
import { HistogramSummary } from './components/HistogramSummary'
import { HistogramTable } from './components/HistogramTable'
import { useHistogram } from './useHistogram'

export function HistogramTab() {
  const histogram = useHistogram()
  const { current, previous, running, error } = histogram

  return (
    <div>
      <div className="flex flex-wrap items-center gap-2 mb-3">
        <Button variant="primary" onClick={() => histogram.capture(false)} disabled={running} title="Counts every object in the heap, garbage included. No GC.">
          {running ? 'capturing…' : 'capture'}
        </Button>
        <Button variant="warning" onClick={() => histogram.capture(true)} disabled={running} title="Runs a full GC first and counts only reachable objects: slower, but garbage doesn't hide a leak">
          capture live (full gc)
        </Button>
        {current && (
          <>
            <SearchInput value={histogram.filter} onChange={histogram.setFilter} placeholder="filter class..." label="filter classes" className="w-56" />
            {previous && <Checkbox checked={histogram.onlyGrowing} onChange={histogram.setOnlyGrowing}>only what grew</Checkbox>}
            <button type="button" onClick={histogram.exportCsv} className="ml-auto font-mono text-xs text-gray-500 hover:text-gray-200">csv</button>
          </>
        )}
      </div>
      {error && <ErrorState text="could not take the histogram" detail={error} />}
      {!current && !error && (
        <EmptyState text="no capture yet" hint="capture once, use the app for a while, capture again: classes that keep growing are where memory goes" />
      )}
      {current && (
        <>
          <HistogramSummary histogram={current} compared={!!previous} />
          <HistogramTable rows={histogram.rows} totalBytes={current.totalBytes} compared={!!previous} />
        </>
      )}
      <Footnote>the JVM stops at a safepoint while the heap is walked (longer on big heaps) · top 500 classes by size</Footnote>
    </div>
  )
}

export function HistogramOff() {
  return <EmptyState text="class histogram is turned off" hint="heimdall.features.heap-histogram=true (off in prod unless set: it pauses the JVM briefly)" />
}
