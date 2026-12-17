import { ReactNode } from 'react'

interface Props {
  title?: ReactNode
  actions?: ReactNode
  children: ReactNode
}

export function Page({ title, actions, children }: Props) {
  return (
    <div className="p-6 max-w-full">
      {(title || actions) && <PageHeader title={title} actions={actions} />}
      {children}
    </div>
  )
}

interface HeaderProps {
  title?: ReactNode
  actions?: ReactNode
}

export function PageHeader({ title, actions }: HeaderProps) {
  return (
    <div className="flex flex-wrap items-center justify-between gap-3 mb-5">
      <h2 className="font-mono text-xs tracking-widest uppercase text-gray-500">{title}</h2>
      {actions && <div className="flex flex-wrap items-center gap-3">{actions}</div>}
    </div>
  )
}
