export function ago(timestamp: number, now = Date.now()): string {
  const seconds = Math.max(0, Math.round((now - timestamp) / 1000))
  if (seconds < 5) return 'just now'
  if (seconds < 60) return `${seconds}s ago`
  const minutes = Math.floor(seconds / 60)
  if (minutes < 60) return `${minutes}m ago`
  const hours = Math.floor(minutes / 60)
  if (hours < 48) return `${hours}h ago`
  return `${Math.floor(hours / 24)}d ago`
}

export function clockTime(value: string | number | Date): string {
  return new Date(value).toLocaleTimeString()
}

export function relativeClock(iso: string | null, now = Date.now()): string {
  if (!iso) return '–'
  const date = new Date(iso)
  const seconds = Math.round((date.getTime() - now) / 1000)
  const amount = Math.abs(seconds) < 60 ? `${Math.abs(seconds)}s` : `${Math.round(Math.abs(seconds) / 60)}m`
  return `${date.toLocaleTimeString()} (${seconds >= 0 ? 'in ' : ''}${amount}${seconds < 0 ? ' ago' : ''})`
}

export function windowLength(ms: number): string {
  if (ms === 0) return 'at once'
  if (ms % 60_000 === 0) return `${ms / 60_000}m`
  return `${Math.round(ms / 1000)}s`
}
