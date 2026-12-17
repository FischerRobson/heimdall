import { useEffect, useRef } from 'react'
import { MonitoredSource } from '../types/standalone'
import { useResource } from './useResource'

export function useRemoteSource(agent: boolean, onUnreachable: () => void) {
  const { data: source, reload } = useResource<MonitoredSource>(agent ? null : 'api/source')
  const unreachable = useRef(onUnreachable)

  useEffect(() => {
    unreachable.current = onUnreachable
  }, [onUnreachable])

  useEffect(() => {
    if (source && !source.connected) unreachable.current()
  }, [source])

  const name = !agent && source ? `${source.name}${source.connected ? '' : ' · unreachable'}` : null
  return { name, reload }
}
