import { useMemo } from 'react'
import { Panel } from '../../../components/ui/Panel'
import { ThreadDump } from '../../../types/threads'
import { threadStateTone } from '../../../utils/colors'
import { clockTime } from '../../../utils/time'
import { diffDumps } from '../dumpUtils'

interface DiffItem {
  key: number
  name: string
  detail: string
}

interface Props {
  base: ThreadDump
  current: ThreadDump
}

function DiffList({ title, color, items }: { title: string, color: string, items: DiffItem[] }) {
  return (
    <Panel label={title} aside={<span className={`font-mono text-xs ${color}`}>{items.length}</span>}>
      <div className="flex flex-col gap-1 max-h-56 overflow-y-auto">
        {items.length === 0 && <div className="font-mono text-xs text-gray-700">none</div>}
        {items.map(item => (
          <div key={item.key} className="flex justify-between gap-2 font-mono text-xs">
            <span className="text-gray-300 truncate">{item.name}</span>
            <span className="text-gray-500 shrink-0">{item.detail}</span>
          </div>
        ))}
      </div>
    </Panel>
  )
}

export function ComparePanel({ base, current }: Props) {
  const diff = useMemo(() => diffDumps(base, current), [base, current])

  return (
    <div className="mb-6">
      <div className="font-mono text-xs text-gray-500 mb-3">
        comparing <span className="text-gray-300">{clockTime(base.timestamp)}</span>
        {' → '}
        <span className="text-gray-300">{clockTime(current.timestamp)}</span>
      </div>
      <div className="flex gap-2 flex-wrap mb-3">
        {diff.stateDelta.map(({ state, before, after }) => {
          const delta = after - before
          return (
            <div key={state} className="bg-gray-900 border border-gray-800 rounded-lg px-3 py-2 font-mono text-xs">
              <span className={threadStateTone(state).text}>{state}</span>
              <span className="text-gray-400 ml-2">{before} → {after}</span>
              {delta !== 0 && (
                <span className={`ml-1.5 ${delta > 0 ? 'text-amber-400' : 'text-gray-500'}`}>({delta > 0 ? '+' : ''}{delta})</span>
              )}
            </div>
          )
        })}
      </div>
      <div className="grid grid-cols-1 md:grid-cols-3 gap-3">
        <DiffList
          title="State changed"
          color="text-amber-400"
          items={diff.changed.map(change => ({ key: change.thread.id, name: change.thread.name, detail: `${change.from} → ${change.thread.state}` }))}
        />
        <DiffList title="New threads" color="text-green-400" items={diff.added.map(thread => ({ key: thread.id, name: thread.name, detail: thread.state }))} />
        <DiffList title="Gone threads" color="text-gray-500" items={diff.removed.map(thread => ({ key: thread.id, name: thread.name, detail: thread.state }))} />
      </div>
    </div>
  )
}
