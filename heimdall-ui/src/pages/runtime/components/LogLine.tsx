import { LogEntry } from '../../../types/runtime'
import { clockTime } from '../../../utils/time'
import { LEVEL_COLORS, normalizeLevel } from '../logLevels'

interface Props {
  entry: LogEntry
  open: boolean
  onToggle: (seq: number) => void
}

export function LogLine({ entry, open, onToggle }: Props) {
  const level = normalizeLevel(entry.level)
  return (
    <div className="py-0.5">
      <button
        type="button"
        onClick={() => onToggle(entry.seq)}
        className="w-full text-left flex gap-2 hover:bg-white/5 rounded px-1"
        aria-expanded={entry.stackTrace ? open : undefined}
      >
        <span className="text-gray-600 shrink-0">{clockTime(entry.timestamp)}</span>
        <span className={`w-12 shrink-0 ${LEVEL_COLORS[level]}`}>{level}</span>
        <span className="text-gray-500 shrink-0 max-w-[14rem] truncate" title={entry.logger}>{entry.logger.split('.').pop()}</span>
        <span className="text-gray-200 break-all">{entry.message}{entry.stackTrace ? ' ⤵' : ''}</span>
      </button>
      {open && entry.stackTrace && (
        <pre className="ml-24 mt-1 mb-2 text-rose-300/80 whitespace-pre-wrap break-all">{entry.stackTrace}</pre>
      )}
    </div>
  )
}
