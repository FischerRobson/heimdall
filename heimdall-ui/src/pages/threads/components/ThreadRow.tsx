import { Disclosure } from '../../../components/ui/Disclosure'
import { ThreadDumpEntry } from '../../../types/threads'
import { threadStateTone } from '../../../utils/colors'
import { ThreadStack } from './ThreadStack'

interface Props {
  thread: ThreadDumpEntry
  open: boolean
  onToggle: () => void
}

export function ThreadRow({ thread, open, onToggle }: Props) {
  const tone = threadStateTone(thread.state, thread.deadlocked)
  const border = thread.deadlocked ? 'border-red-900' : open ? 'border-gray-600' : 'border-gray-800'

  return (
    <Disclosure
      open={open}
      onToggle={onToggle}
      className={`bg-gray-900 ${border}`}
      header={
        <>
          <span className={`w-1.5 h-1.5 rounded-full shrink-0 ${tone.bg}`} />
          <span className="font-mono text-xs text-gray-200 flex-1 truncate">{thread.name}</span>
          {thread.deadlocked && (
            <span className="font-mono text-xs px-2 py-0.5 rounded bg-red-950 text-red-400 border border-red-900 shrink-0">deadlock</span>
          )}
          <span className={`font-mono text-xs px-2 py-0.5 rounded shrink-0 ${tone.text} ${tone.soft}`}>{thread.state}</span>
          {thread.daemon && <span className="font-mono text-gray-700 shrink-0 text-[9px]">daemon</span>}
          <span className="font-mono text-gray-600 shrink-0 w-10 text-right text-[10px]">#{thread.id}</span>
        </>
      }
    >
      <ThreadStack thread={thread} />
    </Disclosure>
  )
}
