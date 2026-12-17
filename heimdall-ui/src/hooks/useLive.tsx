import { createContext, ReactNode, useContext, useEffect, useRef, useState } from 'react'
import { LiveClient, LiveMessage, LiveSocketLike } from './liveClient'
import { wsUrl } from '../utils/api'
import { fetchAuthStatus, needsSignIn, UNAUTHORIZED_EVENT } from '../utils/auth'

interface LiveState {
  client: LiveClient | null
  connected: boolean
  settled: boolean
}

const LiveContext = createContext<LiveState>({ client: null, connected: false, settled: false })

function notifyIfLoggedOut() {
  fetchAuthStatus().then(status => {
    if (needsSignIn(status)) window.dispatchEvent(new Event(UNAUTHORIZED_EVENT))
  })
}

export function LiveProvider({ children }: { children: ReactNode }) {
  const [client, setClient] = useState<LiveClient | null>(null)
  const [connected, setConnected] = useState(false)
  const [settled, setSettled] = useState(false)

  useEffect(() => {
    const live = new LiveClient(
      () => new WebSocket(wsUrl('ws/live')) as unknown as LiveSocketLike,
      open => {
        setConnected(open)
        setSettled(true)
      },
      notifyIfLoggedOut,
    )
    live.connect()
    setClient(live)
    return () => live.stop()
  }, [])

  return <LiveContext.Provider value={{ client, connected, settled }}>{children}</LiveContext.Provider>
}

export function useLiveStatus(): { connected: boolean, settled: boolean } {
  const { connected, settled } = useContext(LiveContext)
  return { connected, settled }
}

export function useLiveChannel<T>(channel: string, onMessage: (message: LiveMessage<T>) => void) {
  const { client } = useContext(LiveContext)
  const callback = useRef(onMessage)
  callback.current = onMessage

  useEffect(() => {
    if (!client) return
    return client.listen(channel, message => callback.current(message as LiveMessage<T>))
  }, [client, channel])
}
