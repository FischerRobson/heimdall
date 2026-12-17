import { useEffect, useState } from 'react'
import { useLiveChannel } from './useLive'
import { Resource, useResource } from './useResource'

export interface LiveResource<T> extends Resource<T> {
  receivedAt: number
}

export function useLiveResource<T>(path: string, channel: string): LiveResource<T> {
  const resource = useResource<T>(path)
  const [receivedAt, setReceivedAt] = useState(() => Date.now())

  useLiveChannel<T>(channel, ({ data }) => resource.setData(data))

  useEffect(() => setReceivedAt(Date.now()), [resource.data])

  return { ...resource, receivedAt }
}
