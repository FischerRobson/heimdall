import { SearchInput } from '../../../components/ui/SearchInput'
import { ToggleGroup } from '../../../components/ui/ToggleGroup'
import { useSelection } from '../../../hooks/useSelection'
import { ThreadDumpEntry } from '../../../types/threads'
import { THREAD_STATES, useThreadFilter } from '../useThreadFilter'
import { ThreadRow } from './ThreadRow'

interface Props {
  threads: ThreadDumpEntry[]
}

export function ThreadList({ threads }: Props) {
  const filter = useThreadFilter(threads)
  const open = useSelection<number>()

  return (
    <>
      <div className="flex items-center gap-2 mb-4 flex-wrap">
        <SearchInput value={filter.search} onChange={filter.setSearch} placeholder="search thread name..." />
        <ToggleGroup options={THREAD_STATES} value={filter.state} onChange={filter.setState} label="thread state" />
      </div>
      <div className="flex flex-col gap-1.5">
        {filter.filtered.length === 0 && (
          <div className="flex items-center justify-center h-32 font-mono text-xs text-gray-700 tracking-widest uppercase">no threads match</div>
        )}
        {filter.filtered.map(thread => (
          <ThreadRow key={thread.id} thread={thread} open={open.isSelected(thread.id)} onToggle={() => open.toggle(thread.id)} />
        ))}
      </div>
    </>
  )
}
