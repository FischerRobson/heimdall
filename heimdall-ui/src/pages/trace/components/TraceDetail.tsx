import { TabBar } from '../../../components/ui/TabBar'
import { useTabs } from '../../../hooks/useTabs'
import { HeimdallTrace } from '../../../types/traces'
import { HttpExchange } from './HttpExchange'
import { SpanWaterfall } from './SpanWaterfall'
import { TraceHeader } from './TraceHeader'
import { TraceSidebar } from './TraceSidebar'

const TABS = ['waterfall', 'request', 'response'] as const

interface Props {
  trace: HeimdallTrace
  onClose: () => void
  otelLink: string | null | undefined
}

export function TraceDetail({ trace, onClose, otelLink }: Props) {
  const tabs = useTabs(TABS)

  return (
    <div className="border-t border-gray-800 bg-gray-950 grid grid-cols-[1fr_280px]">
      <div className="border-r border-gray-800">
        <TraceHeader trace={trace} onClose={onClose} otelLink={otelLink} />
        <TabBar tabs={TABS} state={tabs} label="trace detail" variant="underline" />
        {(trace.warnings?.length ?? 0) > 0 && (
          <div className="px-4 py-2 border-b border-gray-800 bg-amber-950/30">
            {trace.warnings?.map(warning => (
              <div key={warning} className="font-mono text-xs text-amber-300 break-all">⚠ {warning}</div>
            ))}
          </div>
        )}
        <div {...tabs.panelProps(tabs.selected)}>
          {tabs.selected === 'waterfall' && <SpanWaterfall trace={trace} />}
          {tabs.selected === 'request' && (
            <HttpExchange
              headers={trace.requestHeaders}
              body={trace.requestBody}
              masked={['authorization']}
              emptyHeaders={null}
              emptyBody="no request body"
            />
          )}
          {tabs.selected === 'response' && (
            <HttpExchange
              headers={trace.responseHeaders}
              body={trace.responseBody}
              emptyHeaders="no response headers captured"
              emptyBody="no response body"
            />
          )}
        </div>
      </div>
      <TraceSidebar trace={trace} />
    </div>
  )
}
