import { describe, expect, it, vi } from 'vitest'
import { LiveClient, LiveSocketLike } from './liveClient'

class FakeSocket implements LiveSocketLike {
  readyState = 0
  sent: string[] = []
  onopen: (() => void) | null = null
  onmessage: ((event: { data: string }) => void) | null = null
  onclose: (() => void) | null = null
  onerror: (() => void) | null = null
  send(data: string) { this.sent.push(data) }
  close() { this.readyState = 3; this.onclose?.() }
  opened() { this.readyState = 1; this.onopen?.() }
  receive(message: object) { this.onmessage?.({ data: JSON.stringify(message) }) }
}

describe('LiveClient', () => {
  it('subscribes to the channels that have listeners and routes messages', () => {
    const sockets: FakeSocket[] = []
    const status: boolean[] = []
    const client = new LiveClient(() => { const s = new FakeSocket(); sockets.push(s); return s }, c => status.push(c))
    const metrics = vi.fn()
    client.listen('metrics', metrics)
    client.connect()
    sockets[0].opened()
    expect(sockets[0].sent).toEqual(['{"subscribe":["metrics"]}'])

    const off = client.listen('alerts', () => {})
    expect(sockets[0].sent[sockets[0].sent.length - 1]).toBe('{"subscribe":["alerts","metrics"]}')
    off()
    expect(sockets[0].sent[sockets[0].sent.length - 1]).toBe('{"subscribe":["metrics"]}')

    sockets[0].receive({ channel: 'metrics', initial: false, data: 1 })
    sockets[0].receive({ channel: 'alerts', initial: false, data: 2 })
    expect(metrics).toHaveBeenCalledTimes(1)
    expect(status).toEqual([true])
  })

  it('reconnects and asks for its channels again', () => {
    vi.useFakeTimers()
    const sockets: FakeSocket[] = []
    const status: boolean[] = []
    const closed = vi.fn()
    const client = new LiveClient(() => { const s = new FakeSocket(); sockets.push(s); return s }, c => status.push(c), closed, 100)
    client.listen('traces', () => {})
    client.connect()
    sockets[0].opened()
    sockets[0].close()
    expect(status).toEqual([true, false])
    expect(closed).toHaveBeenCalledOnce()
    vi.advanceTimersByTime(100)
    sockets[1].opened()
    expect(sockets[1].sent).toEqual(['{"subscribe":["traces"]}'])
    client.stop()
    expect(sockets.length).toBe(2)
    vi.useRealTimers()
  })

  it('a second listener on a channel does not resubscribe', () => {
    const socket = new FakeSocket()
    const client = new LiveClient(() => socket, () => {})
    client.connect()
    socket.opened()
    client.listen('events', () => {})
    client.listen('events', () => {})
    expect(socket.sent).toEqual(['{"subscribe":[]}', '{"subscribe":["events"]}'])
  })
})
