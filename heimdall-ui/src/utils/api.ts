export class HttpError extends Error {
  readonly status: number

  constructor(status: number, message: string) {
    super(message)
    this.status = status
  }
}

export function apiUrl(path: string): string {
  return new URL(path, document.baseURI).toString()
}

export function wsUrl(path: string): string {
  const url = new URL(path, document.baseURI)
  url.protocol = url.protocol === 'https:' ? 'wss:' : 'ws:'
  return url.toString()
}

async function errorMessage(res: Response): Promise<string> {
  try {
    const body = await res.json()
    if (body && typeof body.message === 'string' && body.message) return body.message
  } catch {
    return `HTTP ${res.status}`
  }
  return `HTTP ${res.status}`
}

export async function request<T>(path: string, init?: RequestInit): Promise<T> {
  const res = await fetch(apiUrl(path), init)
  if (!res.ok) throw new HttpError(res.status, await errorMessage(res))
  const text = await res.text()
  return (text ? JSON.parse(text) : undefined) as T
}

export function getJson<T>(path: string, signal?: AbortSignal): Promise<T> {
  return request<T>(path, { signal })
}

function send<T>(method: string, path: string, body?: unknown): Promise<T> {
  return request<T>(path, {
    method,
    headers: body === undefined ? undefined : { 'Content-Type': 'application/json' },
    body: body === undefined ? undefined : JSON.stringify(body),
  })
}

export function postJson<T = void>(path: string, body?: unknown): Promise<T> {
  return send<T>('POST', path, body)
}

export function putJson<T = void>(path: string, body?: unknown): Promise<T> {
  return send<T>('PUT', path, body)
}

export function deleteJson<T = void>(path: string): Promise<T> {
  return send<T>('DELETE', path)
}

export async function postForBlob(path: string): Promise<Blob> {
  const res = await fetch(apiUrl(path), { method: 'POST' })
  if (!res.ok) throw new HttpError(res.status, await errorMessage(res))
  return res.blob()
}

export function probe(path: string): Promise<boolean> {
  return fetch(apiUrl(path)).then(res => res.ok, () => false)
}
