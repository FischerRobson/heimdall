export function formatBytes(bytes: number | null | undefined): string {
  if (bytes == null || !Number.isFinite(bytes)) return '–'
  const sign = bytes < 0 ? '-' : ''
  let value = Math.abs(bytes)
  const units = ['B', 'KB', 'MB', 'GB', 'TB']
  let unit = 0
  while (value >= 1024 && unit < units.length - 1) {
    value /= 1024
    unit++
  }
  const digits = unit === 0 ? 0 : value >= 100 ? 0 : value >= 10 ? 1 : 2
  return `${sign}${value.toFixed(digits)} ${units[unit]}`
}

export function formatCount(value: number | null | undefined): string {
  return value == null ? '–' : value.toLocaleString('en-US')
}

export function formatMs(ms: number): string {
  return ms >= 1000 ? `${(ms / 1000).toFixed(2)}s` : `${ms.toFixed(ms < 10 ? 2 : 0)}ms`
}

export function simpleName(qualified: string): string {
  return qualified.slice(qualified.lastIndexOf('.') + 1)
}

export function plural(count: number, word: string): string {
  return `${count} ${word}${count === 1 ? '' : 's'}`
}

export function signed(text: string, value: number): string {
  return value > 0 ? `+${text}` : text
}

export function formatMemory(bytes: number): string {
  if (bytes < 1024 ** 3) return `${(bytes / 1024 ** 2).toFixed(0)} MB`
  return `${(bytes / 1024 ** 3).toFixed(2)} GB`
}

export function formatLatency(ms: number): string {
  if (ms >= 1000) return `${(ms / 1000).toFixed(2)}s`
  return ms >= 10 ? ms.toFixed(0) : ms.toFixed(1)
}

export function applicationFrame(stack: string[]): string {
  return stack.find(frame => !/^(java\.base\/|jdk\.[\w.]+\/|java\.|jdk\.|sun\.)/.test(frame)) ?? stack[0] ?? '(no stack)'
}
