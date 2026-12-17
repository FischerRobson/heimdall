import { useCallback, useState } from 'react'
import { useAction } from '../../hooks/useAction'
import { useResource } from '../../hooks/useResource'
import { LocalJvm, MonitoredSource } from '../../types/standalone'
import { postJson } from '../../utils/api'

export function useLocalJvms(onConnected: () => void) {
  const jvms = useResource<LocalJvm[]>('api/standalone/jvms', { pollMs: 5000 })
  const source = useResource<MonitoredSource>('api/source', { pollMs: 5000 })
  const [attaching, setAttaching] = useState<string | null>(null)
  const watch = useAction((pid: string) => postJson('api/standalone/jvms', { pid }).then(() => true))
  const { reload: reloadJvms } = jvms
  const { reload: reloadSource } = source
  const { run } = watch

  const choose = useCallback(async (pid: string) => {
    setAttaching(pid)
    const attached = await run(pid)
    setAttaching(null)
    if (!attached) return
    reloadJvms()
    reloadSource()
    onConnected()
  }, [run, reloadJvms, reloadSource, onConnected])

  return {
    jvms: jvms.data,
    source: source.data,
    error: watch.error ?? jvms.error,
    reload: reloadJvms,
    attaching,
    choose,
  }
}
