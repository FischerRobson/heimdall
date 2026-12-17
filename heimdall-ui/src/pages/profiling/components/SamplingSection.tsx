import { useState } from 'react'
import { FlameNode, ProfilingStatus } from '../../../types/profiling'
import { EmptyState } from '../../../components/PageState'
import { Button } from '../../../components/ui/Button'
import { SearchInput } from '../../../components/ui/SearchInput'
import { SectionTitle } from '../../../components/ui/SectionTitle'
import { Footnote } from '../../../components/ui/Text'
import { FlameGraph } from '../FlameGraph'

interface Props {
  sampling: ProfilingStatus['sampling']
  tree: FlameNode
  onStart: () => void
  onStop: () => void
  onClear: () => void
}

export function SamplingSection({ sampling, tree, onStart, onStop, onClear }: Props) {
  const [search, setSearch] = useState('')
  const running = sampling.sampling

  return (
    <section>
      <div className="flex flex-wrap items-center gap-2 mb-3">
        <SectionTitle as="h2" className="mr-3">CPU flame graph</SectionTitle>
        {running
          ? <Button variant="danger" onClick={onStop}>stop sampling</Button>
          : <Button variant="primary" onClick={onStart}>start sampling</Button>}
        <Button variant="quiet" onClick={onClear}>clear</Button>
        <span className="font-mono text-xs text-gray-500">
          {sampling.samples} samples{running && <span className="text-green-400"> · ● sampling every 20 ms</span>}
        </span>
        <SearchInput value={search} onChange={setSearch} placeholder="highlight frames..." label="search frames" className="ml-auto w-56" />
      </div>
      {tree.value > 0
        ? <FlameGraph root={tree} search={search} />
        : <EmptyState text="no samples yet" hint={running ? 'samples are taken from threads running on a CPU — put some load on the app' : 'start sampling to see where CPU time goes'} />}
      <Footnote className="mt-2">
        width = share of samples · calls grow downward · click to zoom · sampling stops by itself after 5 minutes without this page open
      </Footnote>
    </section>
  )
}
