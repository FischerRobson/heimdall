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
  /** W3C trace id: OpenTelemetry's, the caller's (traceparent) or a new one */
  traceId?: string | null
  parentSpanId?: string | null
  /** likely problems that didn't fail, e.g. an N+1 query */
  warnings?: string[]
  httpMethod: string
  path: string
  // route template of the matched endpoint, e.g. /orders/{id}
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
  /** e.g. https://jaeger.example/trace/{traceId} */
  otelLink: string | null
  openTelemetry: boolean
  bytes: number
}

/** The link to this trace in the tracing backend, when one is configured. */
export function traceLink(template: string | null | undefined, traceId: string | null | undefined): string | null {
  if (!template || !traceId) return null
  return template.replace('{traceId}', encodeURIComponent(traceId))
}
