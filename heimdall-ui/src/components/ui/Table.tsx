import { HTMLAttributes, ReactNode } from 'react'

export interface Column {
  label?: ReactNode
  align?: 'left' | 'right'
  title?: string
  className?: string
}

interface Props {
  columns: (Column | false | null | undefined)[]
  className?: string
  stickyHead?: boolean
  children: ReactNode
}

export function Table({ columns, className = '', stickyHead = false, children }: Props) {
  return (
    <table className={`w-full font-mono text-xs ${className}`}>
      <thead className={stickyHead ? 'sticky top-0 bg-gray-950' : undefined}>
        <tr className="text-gray-600 text-left">
          {columns.filter(column => !!column).map((column, index) => (
            <th
              key={index}
              title={column.title}
              className={`font-normal py-1 ${column.align === 'right' ? 'text-right' : ''} ${column.className ?? ''}`}
            >
              {column.label}
            </th>
          ))}
        </tr>
      </thead>
      <tbody>{children}</tbody>
    </table>
  )
}

export function TableRow({ className = '', ...rest }: HTMLAttributes<HTMLTableRowElement>) {
  return <tr className={`border-t border-gray-800/70 ${className}`} {...rest} />
}
