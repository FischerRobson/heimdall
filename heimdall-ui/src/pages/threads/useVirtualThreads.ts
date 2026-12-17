import { useState } from 'react'
import { VirtualThreadsDump } from '../../types/diagnostics'
import { postForBlob, postJson } from '../../utils/api'
import { downloadBlob, timestampedName } from '../../utils/download'

export function useVirtualThreads() {
  const [dump, setDump] = useState<VirtualThreadsDump | null>(null)
  const [running, setRunning] = useState(false)
  const [error, setError] = useState<string | null>(null)

  const capture = () => {
    setRunning(true)
    setError(null)
    postJson<VirtualThreadsDump>('api/diagnostics/virtual-threads')
      .then(setDump)
      .catch((err: Error) => setError(err.message))
      .finally(() => setRunning(false))
  }

  const download = () => {
    postForBlob('api/diagnostics/virtual-threads/download')
      .then(blob => downloadBlob(`${timestampedName('heimdall-threads-full')}.json`, blob))
      .catch((err: Error) => setError(err.message))
  }

  return { dump, running, error, capture, download }
}
