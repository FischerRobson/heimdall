import { ReactNode } from 'react'
import { KeyValueRow } from '../../../components/ui/KeyValue'
import { SectionTitle } from '../../../components/ui/SectionTitle'
import { HeimdallTrace } from '../../../types/traces'
import { clockTime } from '../../../utils/time'

const SECRET_COOKIES = ['session', 'token']

interface Props {
  trace: HeimdallTrace
}

function Section({ title, count, children }: { title: string, count?: number, children: ReactNode }) {
  return (
    <div>
      <SectionTitle count={count}>{title}</SectionTitle>
      {children}
    </div>
  )
}

function None({ text = 'none' }: { text?: string }) {
  return <div className="font-mono text-xs text-gray-700">{text}</div>
}

function AuthRows({ headers }: { headers: Record<string, string> | undefined }) {
  if (headers?.authorization) {
    return (
      <>
        <KeyValueRow label="type" value="Bearer JWT" emphasis="highlight" />
        <KeyValueRow label="token" value={`${headers.authorization.substring(0, 20)}...`} emphasis="muted" />
      </>
    )
  }
  if (headers?.['x-api-key']) {
    return (
      <>
        <KeyValueRow label="type" value="API Key" emphasis="highlight" />
        <KeyValueRow label="key" value={`${headers['x-api-key'].substring(0, 14)}...`} emphasis="muted" />
      </>
    )
  }
  return <None text="no auth present" />
}

export function TraceSidebar({ trace }: Props) {
  const params = Object.entries(trace.queryParams ?? {})
  const cookies = Object.entries(trace.cookies ?? {})
  const errors = trace.spans.filter(span => span.error).length

  return (
    <div className="p-4 flex flex-col gap-5">
      <Section title="Summary">
        <KeyValueRow label="method" value={trace.httpMethod} emphasis="highlight" />
        <KeyValueRow label="status" value={trace.status} emphasis={trace.status < 400 ? 'highlight' : 'default'} />
        <KeyValueRow label="duration" value={`${trace.duration}ms`} />
        <KeyValueRow label="spans" value={trace.spans.length} />
        <KeyValueRow label="errors" value={errors} />
        <KeyValueRow label="time" value={clockTime(trace.timestamp)} />
      </Section>
      <Section title="Params" count={params.length}>
        {params.length > 0
          ? params.map(([key, value]) => <KeyValueRow key={key} label={key} value={value} emphasis="highlight" />)
          : <None />}
      </Section>
      <Section title="Auth">
        <AuthRows headers={trace.requestHeaders} />
      </Section>
      <Section title="Cookies" count={cookies.length}>
        {cookies.length > 0
          ? cookies.map(([key, value]) => {
            const secret = SECRET_COOKIES.includes(key)
            return <KeyValueRow key={key} label={key} value={secret ? `${value.substring(0, 8)}...` : value} emphasis={secret ? 'muted' : 'default'} />
          })
          : <None />}
      </Section>
    </div>
  )
}
