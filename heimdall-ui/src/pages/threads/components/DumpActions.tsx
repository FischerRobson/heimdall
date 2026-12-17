import { Button } from '../../../components/ui/Button'
import { ThreadDump } from '../../../types/threads'
import { downloadJson, downloadText, timestampedName } from '../../../utils/download'
import { toJstackText } from '../dumpUtils'

interface Props {
  dump: ThreadDump | null
  capturing: boolean
  onCapture?: () => void
}

export function DumpActions({ dump, capturing, onCapture }: Props) {
  const name = dump ? timestampedName('heimdall-threads', new Date(dump.timestamp)) : ''

  return (
    <>
      {dump && (
        <>
          <Button onClick={() => downloadJson(`${name}.json`, dump)}>export json</Button>
          <Button onClick={() => downloadText(`${name}.txt`, toJstackText(dump))} title="jstack-style text, readable by thread dump analyzers">export txt</Button>
        </>
      )}
      {onCapture && (
        <Button variant="primary" onClick={onCapture} disabled={capturing}>{capturing ? 'capturing…' : 'capture dump'}</Button>
      )}
    </>
  )
}
