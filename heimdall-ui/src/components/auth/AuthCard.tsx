import { FormEvent, ReactNode } from 'react'

interface Props {
  onSubmit?: (event: FormEvent) => void
  children: ReactNode
}

const CARD = 'w-full max-w-sm bg-gray-900 border border-gray-700 rounded-xl p-6 flex flex-col gap-4'

export function AuthCard({ onSubmit, children }: Props) {
  const content = (
    <>
      <h1 className="text-white font-mono text-xl tracking-widest">HEIMDALL</h1>
      {children}
    </>
  )
  return (
    <div className="min-h-screen bg-gray-950 flex items-center justify-center p-6">
      {onSubmit
        ? <form onSubmit={onSubmit} className={CARD}>{content}</form>
        : <div className={CARD}>{content}</div>}
    </div>
  )
}
