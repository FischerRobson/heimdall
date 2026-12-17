import { Panel } from '../../../components/ui/Panel'
import { ThreadDump } from '../../../types/threads'
import { clockTime } from '../../../utils/time'

interface Props {
  dump: ThreadDump
}

export function DumpSummary({ dump }: Props) {
  return (
    <div className="grid grid-cols-3 gap-3 mb-6">
      <Panel label="Threads">
        <div className="font-mono text-2xl font-medium text-blue-400">{dump.threadCount}</div>
      </Panel>
      <Panel label="Deadlocked">
        <div className={`font-mono text-2xl font-medium ${dump.deadlockedThreadCount > 0 ? 'text-red-500' : 'text-green-400'}`}>
          {dump.deadlockedThreadCount}
        </div>
      </Panel>
      <Panel label="Captured at">
        <div className="font-mono text-sm text-gray-300">{clockTime(dump.timestamp)}</div>
      </Panel>
    </div>
  )
}
