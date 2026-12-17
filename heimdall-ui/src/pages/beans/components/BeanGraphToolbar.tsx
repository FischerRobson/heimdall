import { Button } from '../../../components/ui/Button'
import { SearchInput } from '../../../components/ui/SearchInput'
import { BeanGraph, ColorBy } from '../useBeanGraph'
import { ScopeChip } from './ScopeChip'

const COLOR_MODES: ColorBy[] = ['health', 'scope']

interface Props {
  graph: BeanGraph
  slowThresholdMs: number | null
  onClearStats?: () => void
}

function modeTitle(mode: ColorBy, slowThresholdMs: number | null) {
  if (mode === 'scope') return 'color nodes by CDI scope'
  return `green ok · amber avg > ${slowThresholdMs ?? '?'}ms · red has errors · gray no stats`
}

export function BeanGraphToolbar({ graph, slowThresholdMs, onClearStats }: Props) {
  return (
    <div className="flex items-center gap-3 px-5 py-3 border-b border-gray-700 flex-wrap">
      <h2 className="text-gray-400 font-mono text-xs tracking-widest uppercase">Bean Graph</h2>
      <SearchInput value={graph.search} onChange={graph.setSearch} placeholder="search beans..." className="w-44" />
      <div className="flex gap-2 flex-wrap">
        {graph.scopes.map(scope => (
          <ScopeChip key={scope} scope={scope} hidden={graph.hiddenScopes.has(scope)} onToggle={() => graph.hiddenScopes.toggle(scope)} />
        ))}
      </div>
      <div className="ml-auto flex border border-gray-700 rounded-md overflow-hidden" role="group" aria-label="color by">
        {COLOR_MODES.map(mode => (
          <button
            key={mode}
            type="button"
            aria-pressed={graph.colorBy === mode}
            onClick={() => graph.setColorBy(mode)}
            title={modeTitle(mode, slowThresholdMs)}
            className={`px-2.5 py-1.5 font-mono text-xs transition-all ${
              graph.colorBy === mode ? 'bg-white/10 text-gray-200' : 'text-gray-500 hover:text-gray-300 hover:bg-white/5'
            }`}
          >
            {mode}
          </button>
        ))}
      </div>
      {onClearStats && (
        <Button size="md" caps={false} onClick={onClearStats} title="reset the call counters of every bean">clear stats</Button>
      )}
      <Button size="md" caps={false} onClick={graph.reset}>reset</Button>
    </div>
  )
}
