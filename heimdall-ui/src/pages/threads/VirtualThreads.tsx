import { Button } from '../../components/ui/Button'
import { SectionTitle } from '../../components/ui/SectionTitle'
import { Hint } from '../../components/ui/Text'
import { useFeature } from '../../hooks/useFeatures'
import { formatCount } from '../../utils/format'
import { StackGroups } from './components/StackGroups'
import { useVirtualThreads } from './useVirtualThreads'

export function VirtualThreads() {
  const admin = useFeature('admin')
  const { dump, running, error, capture, download } = useVirtualThreads()

  return (
    <section className="mt-8">
      <div className="flex items-center gap-2 mb-3 flex-wrap">
        <SectionTitle as="h2" className="mr-3">Virtual threads</SectionTitle>
        {admin && (
          <>
            <Button variant="primary" onClick={capture} disabled={running}>
              {running ? 'capturing…' : dump ? 'capture again' : 'capture full dump'}
            </Button>
            <Button onClick={download} title="The whole dump as JSON (same as jcmd Thread.dump_to_file -format=json)">download json</Button>
          </>
        )}
        {dump && (
          <span className="font-mono text-xs text-gray-500">
            {formatCount(dump.totalThreads)} threads · <span className="text-sky-400">{formatCount(dump.virtualThreads)} virtual</span>
          </span>
        )}
      </div>
      {error && <p className="font-mono text-xs text-rose-400 mb-2">{error}</p>}
      {!dump && !error && (
        <Hint>the dump above comes from ThreadMXBean, which doesn&apos;t see virtual threads — capture a full dump to count and group them</Hint>
      )}
      {dump && (
        <div className="grid grid-cols-3 gap-5">
          <div>
            <SectionTitle className="mb-1">By executor</SectionTitle>
            <table className="w-full font-mono text-xs">
              <tbody>
                {dump.containers.map(container => (
                  <tr key={container.name} className="border-t border-gray-800/70">
                    <td className="py-1 pr-2 text-gray-300 break-all">{container.name}</td>
                    <td className="py-1 text-right text-gray-200">{formatCount(container.threads)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <div className="col-span-2">
            <SectionTitle className="mb-1">Same stack, grouped</SectionTitle>
            <StackGroups groups={dump.stacks} />
          </div>
        </div>
      )}
    </section>
  )
}
