import { ReactNode } from 'react'

interface Props {
  connected: boolean
  children: ReactNode
}

export function Header({ connected, children }: Props) {
  return (
    <header className="mb-8 flex flex-wrap items-center gap-3">
      <h1 className="text-white font-mono text-2xl tracking-widest">HEIMDALL</h1>
      {connected
        ? <span className="font-mono text-green-400 text-sm">● live</span>
        : <span className="font-mono text-red-400 text-sm">● offline</span>}
      {children}
    </header>
  )
}
