import { ClassHistogram } from '../../../types/diagnostics'
import { formatBytes, formatCount } from '../../../utils/format'

interface Props {
  histogram: ClassHistogram
  compared: boolean
}

export function HistogramSummary({ histogram, compared }: Props) {
  return (
    <p className="font-mono text-xs text-gray-500 mb-2">
      {formatCount(histogram.classes)} classes · {formatCount(histogram.totalInstances)} objects · {formatBytes(histogram.totalBytes)}
      {' '}· {histogram.live ? 'live objects (after full GC)' : 'all objects (garbage included)'} · took {histogram.tookMs} ms
      {compared && <span className="text-sky-400"> · Δ vs previous capture</span>}
    </p>
  )
}
