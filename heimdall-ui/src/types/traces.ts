export interface HeimdallSpan {
  id: string
  parentId: string | null
  className: string
  methodName: string
  layer: string
  startTime: number
  duration: number
  error: string | null
  tags: Record<string, string> | null
}

export interface HeimdallTrace {
  id: string
  traceId?: string | null
  parentSpanId?: string | null
  warnings?: string[]
  httpMethod: string
  path: string
  route: string | null
  status: number
  startTime: number
  duration: number
  timestamp: string
  requestHeaders: Record<string, string>
  queryParams: Record<string, string>
  cookies: Record<string, string>
  requestBody: string | null
  responseHeaders: Record<string, string>
  responseBody: string | null
  spans: HeimdallSpan[]
}
export interface TraceSettings {
  sampleRate: number
  otelLink: string | null
  openTelemetry: boolean
  bytes: number
}

export function traceLink(template: string | null | undefined, traceId: string | null | undefined): string | null {
  if (!template || !traceId) return null
  return template.replace('{traceId}', encodeURIComponent(traceId))
}
