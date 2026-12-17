import { CopyButton } from '../../../components/CopyButton'
import { ThreadDumpEntry } from '../../../types/threads'

interface Props {
  thread: ThreadDumpEntry
}

function stackText(thread: ThreadDumpEntry) {
  return thread.stackTrace.map(frame => `  at ${frame}`).join('\n')
}

export function ThreadStack({ thread }: Props) {
  const stack = stackText(thread)

  return (
    <div className="border-t border-gray-800 px-4 py-3 bg-gray-950">
      {(thread.lockName || thread.lockOwnerName) && (
        <div className="mb-3 font-mono text-xs text-amber-400 flex flex-col gap-0.5">
          {thread.lockName && <div>waiting on {thread.lockName}</div>}
          {thread.lockOwnerName && <div>held by {thread.lockOwnerName} (#{thread.lockOwnerId})</div>}
        </div>
      )}
      {thread.stackTrace.length === 0
        ? <div className="font-mono text-xs text-gray-700">no stack trace</div>
        : (
          <div className="relative">
            <div className="absolute top-0 right-0">
              <CopyButton text={`"${thread.name}" #${thread.id} ${thread.state}\n${stack}`} />
            </div>
            <pre className="font-mono text-xs text-gray-400 whitespace-pre-wrap break-all pr-16">{stack}</pre>
          </div>
        )}
    </div>
  )
}
