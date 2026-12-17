import { openPage } from '../../../hooks/useHashPage'
import { ErrorGroup } from '../../../types/errors'

const SOURCE_TITLE: Record<string, string> = {
  trace: 'an HTTP request answered 5xx',
  method: 'thrown out of a monitored bean method',
  log: 'logged at ERROR with the exception',
}

interface Props {
  group: ErrorGroup
}

export function ErrorGroupDetail({ group }: Props) {
  return (
    <div className="mt-2 ml-1">
      <div className="flex gap-2 mb-2 items-center flex-wrap">
        {group.sources.map(source => (
          <span key={source} title={SOURCE_TITLE[source]} className="px-1.5 py-0.5 rounded border border-gray-700 text-gray-400">{source}</span>
        ))}
        {group.traceIds.length > 0 && (
          <button
            type="button"
            onClick={() => openPage('trace', { ids: group.traceIds.join(',') })}
            className="px-2 py-0.5 rounded border border-sky-500 text-sky-400 hover:bg-sky-400/10"
          >
            open {group.traceIds.length} traces →
          </button>
        )}
      </div>
      {group.message && <div className="text-gray-300 whitespace-pre-wrap break-all mb-2">{group.message}</div>}
      <pre className="text-gray-500 whitespace-pre-wrap break-all">
        {group.stack.length ? group.stack.join('\n') : '(no stack: the response was a 5xx without an exception)'}
      </pre>
    </div>
  )
}
