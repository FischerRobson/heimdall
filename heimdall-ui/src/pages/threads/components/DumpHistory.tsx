import { MicroLabel } from '../../../components/ui/Panel'
import { ThreadDumpSummary } from '../../../types/threads'
import { clockTime } from '../../../utils/time'

interface Props {
  history: ThreadDumpSummary[]
  openId: string | null
  baseId: string | null
  onOpen: (id: string) => void
  onCompare: (id: string) => void
}

function borderOf(open: boolean, base: boolean) {
  if (open) return 'border-green-400'
  return base ? 'border-amber-400' : 'border-gray-800'
}

export function DumpHistory({ history, openId, baseId, onOpen, onCompare }: Props) {
  if (history.length === 0) return null

  return (
    <div className="mb-6">
      <MicroLabel className="block mb-2">History · click to open · &quot;vs&quot; to compare with the open dump</MicroLabel>
      <div className="flex gap-2 flex-wrap">
        {history.map(summary => {
          const open = openId === summary.id
          const base = baseId === summary.id
          return (
            <div key={summary.id} className={`flex items-center rounded border overflow-hidden font-mono text-xs ${borderOf(open, base)}`}>
              <button
                type="button"
                onClick={() => onOpen(summary.id)}
                className={`px-2.5 py-1 transition-colors hover:bg-white/5 ${open ? 'text-green-400' : 'text-gray-400'}`}
              >
                {clockTime(summary.timestamp)}
                <span className="text-gray-600 ml-1.5">{summary.threadCount}t</span>
                {summary.deadlockedThreadCount > 0 && <span className="text-red-400 ml-1.5">●</span>}
              </button>
              {!open && openId && (
                <button
                  type="button"
                  aria-pressed={base}
                  onClick={() => onCompare(summary.id)}
                  className={`px-2 py-1 border-l border-gray-800 transition-colors hover:bg-white/5 ${base ? 'text-amber-400' : 'text-gray-600'}`}
                  title="compare the open dump against this one"
                >
                  vs
                </button>
              )}
            </div>
          )
        })}
      </div>
    </div>
  )
}
