import { ReactNode } from 'react'
import { Sort } from '../../hooks/useSort'

interface Props<K extends string> {
  sortKey: K
  sort: Pick<Sort<unknown, K>, 'key' | 'direction' | 'sortBy'>
  title?: string
  align?: 'left' | 'right'
  className?: string
  children: ReactNode
}

export function SortHeader<K extends string>({ sortKey, sort, title, align = 'right', className = 'py-2 px-2', children }: Props<K>) {
  const active = sort.key === sortKey
  const arrow = active ? (sort.direction === 'desc' ? ' ↓' : ' ↑') : ''
  const ariaSort = active ? (sort.direction === 'desc' ? 'descending' : 'ascending') : 'none'

  return (
    <th className={`font-normal ${align === 'right' ? 'text-right' : 'text-left'} ${className}`} title={title} aria-sort={ariaSort}>
      <button type="button" onClick={() => sort.sortBy(sortKey)} className="uppercase tracking-widest hover:text-gray-300">
        {children}{arrow}
      </button>
    </th>
  )
}
