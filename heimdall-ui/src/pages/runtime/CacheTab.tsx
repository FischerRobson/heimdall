import { EmptyState, ErrorState, LoadingState } from '../../components/PageState'
import { Button } from '../../components/ui/Button'
import { Table, TableRow } from '../../components/ui/Table'
import { Hint } from '../../components/ui/Text'
import { useCaches } from './useCaches'

const COLUMNS = [{ label: 'cache' }, { label: 'entries', align: 'right' as const }, {}]

export function CacheTab() {
  const { caches, canInvalidate, error, reload, invalidate } = useCaches()

  if (error && !caches) return <ErrorState text="could not load the caches" detail={error} onRetry={reload} />
  if (!caches) return <LoadingState />
  if (caches.length === 0) return <EmptyState text="no caches" hint="caches declared with @CacheResult show up here" />

  return (
    <div>
      <Table columns={COLUMNS}>
        {caches.map(cache => (
          <TableRow key={cache.name}>
            <td className="py-1.5 text-gray-200">{cache.name}</td>
            <td className="py-1.5 text-right text-gray-300">{cache.size ?? '–'}</td>
            <td className="py-1.5 text-right">
              {canInvalidate && <Button variant="destructive" size="sm" caps={false} onClick={() => invalidate(cache.name)}>invalidate</Button>}
            </td>
          </TableRow>
        ))}
      </Table>
      {canInvalidate
        ? <Button variant="destructive" caps={false} className="mt-3" onClick={() => invalidate()}>invalidate all</Button>
        : <Hint className="mt-3">read-only (heimdall.features.cache-control)</Hint>}
    </div>
  )
}
