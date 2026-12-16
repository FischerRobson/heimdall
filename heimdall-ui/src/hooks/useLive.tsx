import { createContext, ReactNode, useContext, useEffect, useRef, useState } from 'react'
import { LiveClient, LiveMessage, LiveSocketLike } from './liveClient'
import { apiUrl, wsUrl } from '../utils/api'
import { UNAUTHORIZED_EVENT } from '../components/AuthGate'

interface LiveState {
  client: LiveClient | null
  /** the socket is open */
  connected: boolean
  /** the first connection attempt finished, one way or the other */
  settled: boolean
}

const LiveContext = createContext<LiveState>({ client: null, connected: false, settled: false })

function notifyIfLoggedOut() {
  fetch(apiUrl('api/auth/status'))
    .then(res => (res.ok ? res.json() : null))
    .then((status: { required: boolean, authenticated: boolean } | null) => {
      if (status?.required && !status.authenticated) window.dispatchEvent(new Event(UNAUTHORIZED_EVENT))
    })
    .catch(() => {})
}

/** Opens /heimdall/ws/live once for the whole dashboard. */
export function LiveProvider({ children }: { children: ReactNode }) {
  const [client, setClient] = useState<LiveClient | null>(null)
  const [connected, setConnected] = useState(false)
  const [settled, setSettled] = useState(false)

  useEffect(() => {
    const live = new LiveClient(
      // the browser's WebSocket passes events to its handlers; LiveClient ignores them
      () => new WebSocket(wsUrl('ws/live')) as unknown as LiveSocketLike,
      open => {
        setConnected(open)
        setSettled(true)
      },
      // a socket refused for lack of a session looks like any other close: ask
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

/**
 * Calls {@code onMessage} for each message on the channel: first its current state
 * ({@code initial}), then its updates; again with the state after a reconnect.
 */
export function useLiveChannel<T>(channel: string, onMessage: (message: LiveMessage<T>) => void) {
  const { client } = useContext(LiveContext)
  const callback = useRef(onMessage)
  callback.current = onMessage

  useEffect(() => {
    if (!client) return
    return client.listen(channel, message => callback.current(message as LiveMessage<T>))
  }, [client, channel])
}
