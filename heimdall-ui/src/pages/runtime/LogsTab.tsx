import { EmptyState } from '../../components/PageState'
import { Button } from '../../components/ui/Button'
import { SearchInput } from '../../components/ui/SearchInput'
import { LevelToggles } from './components/LevelToggles'
import { LogView } from './components/LogView'
import { useLogFilter } from './useLogFilter'
import { useLogStream } from './useLogStream'

export function LogsTab() {
  const stream = useLogStream()
  const filter = useLogFilter(stream.entries)

  return (
    <div>
      <div className="flex flex-wrap items-center gap-2 mb-3">
        <SearchInput value={filter.text} onChange={filter.setText} placeholder="filter message or logger..." label="filter logs" className="w-64" />
        <LevelToggles isOn={filter.isOn} onToggle={filter.toggleLevel} />
        <Button className="ml-auto" onClick={stream.paused ? stream.resume : stream.pause}>
          {stream.paused ? `resume (${stream.bufferedCount})` : 'pause'}
        </Button>
        <span className={`font-mono text-xs ${stream.connected ? 'text-green-400' : 'text-gray-600'}`}>
          {stream.connected ? '● live' : '○ reconnecting'}
        </span>
      </div>
      {filter.shown.length === 0
        ? <EmptyState text="no log lines" hint="lines appear as the application logs; Heimdall's own logs are not shown" />
        : <LogView entries={filter.shown} follow={!stream.paused} />}
    </div>
  )
}
