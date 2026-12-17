import { CopyButton } from '../../../components/CopyButton'
import { KeyValueRow } from '../../../components/ui/KeyValue'
import { SectionTitle } from '../../../components/ui/SectionTitle'
import { CodeBlock } from '../../../components/ui/Text'

interface Props {
  headers: Record<string, string> | null | undefined
  body: string | null
  masked?: string[]
  emptyHeaders: string | null
  emptyBody: string
}

function Empty({ text }: { text: string }) {
  return <div className="font-mono text-xs text-gray-700">{text}</div>
}

export function HttpExchange({ headers, body, masked = [], emptyHeaders, emptyBody }: Props) {
  const entries = Object.entries(headers ?? {})

  return (
    <div className="p-4 flex flex-col gap-4">
      <div>
        <SectionTitle count={entries.length}>Headers</SectionTitle>
        {entries.map(([name, value]) => {
          const hidden = masked.includes(name)
          return <KeyValueRow key={name} label={name} value={hidden ? `${value.substring(0, 20)}...` : value} emphasis={hidden ? 'muted' : 'default'} />
        })}
        {entries.length === 0 && emptyHeaders && <Empty text={emptyHeaders} />}
      </div>
      {body
        ? (
          <div>
            <SectionTitle actions={<CopyButton text={body} />}>Body</SectionTitle>
            <CodeBlock>{body}</CodeBlock>
          </div>
        )
        : <Empty text={emptyBody} />}
    </div>
  )
}
