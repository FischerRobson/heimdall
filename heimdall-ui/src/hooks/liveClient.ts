/** A message from /heimdall/ws/live. */
export interface LiveMessage<T = unknown> {
  channel: string
  /** the channel's current state, right after subscribing; otherwise an update */
  initial: boolean
  data: T
}

export type LiveListener = (message: LiveMessage) => void

export interface LiveSocketLike {
  readyState: number
  send(data: string): void
  close(): void
  onopen: (() => void) | null
  onmessage: ((event: { data: string }) => void) | null
  onclose: (() => void) | null
  onerror: (() => void) | null
}

const OPEN = 1

/**
 * One WebSocket for every live channel. Pages add listeners; the client keeps the
 * server's subscription equal to the channels that have one, and reconnects (asking
 * again for every channel, which resends their state) when the connection drops.
 */
export class LiveClient {
  private socket: LiveSocketLike | null = null
  private readonly listeners = new Map<string, Set<LiveListener>>()
  private reconnectTimer: ReturnType<typeof setTimeout> | null = null
  private stopped = false

  private readonly open: () => LiveSocketLike
  private readonly onStatus: (connected: boolean) => void
  private readonly onClosed: () => void
  private readonly reconnectDelayMs: number

  constructor(open: () => LiveSocketLike, onStatus: (connected: boolean) => void,
    onClosed: () => void = () => {}, reconnectDelayMs = 2000) {
    this.open = open
    this.onStatus = onStatus
    this.onClosed = onClosed
    this.reconnectDelayMs = reconnectDelayMs
  }

  connect() {
    this.stopped = false
    const socket = this.open()
    this.socket = socket
    socket.onopen = () => {
      this.onStatus(true)
      this.sendSubscription()
    }
    socket.onmessage = event => {
      const message = JSON.parse(event.data) as LiveMessage
      this.listeners.get(message.channel)?.forEach(listener => listener(message))
    }
    socket.onclose = () => {
      if (this.stopped) return
      this.onStatus(false)
      this.onClosed()
      this.reconnectTimer = setTimeout(() => this.connect(), this.reconnectDelayMs)
    }
    socket.onerror = () => socket.close()
  }

  stop() {
    this.stopped = true
    if (this.reconnectTimer) clearTimeout(this.reconnectTimer)
    this.socket?.close()
  }

  /** @returns the function that removes the listener */
  listen(channel: string, listener: LiveListener): () => void {
    let set = this.listeners.get(channel)
    const added = !set
    if (!set) {
      set = new Set()
      this.listeners.set(channel, set)
    }
    set.add(listener)
    if (added) this.sendSubscription()
    return () => {
      set.delete(listener)
      if (set.size === 0) {
        this.listeners.delete(channel)
        this.sendSubscription()
      }
    }
  }

  channels(): string[] {
    return [...this.listeners.keys()].sort()
  }

  private sendSubscription() {
    if (this.socket?.readyState === OPEN) {
      this.socket.send(JSON.stringify({ subscribe: this.channels() }))
    }
  }
}
