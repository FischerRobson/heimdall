import { ReactNode } from 'react'
import { Button } from './ui/Button'

function Frame({ children }: { children: ReactNode }) {
  return <div className="flex flex-col items-center justify-center gap-3 h-64">{children}</div>
}

interface LoadingProps {
  text?: string
}

export function LoadingState({ text = 'loading…' }: LoadingProps) {
  return (
    <Frame>
      <p className="font-mono text-xs text-gray-600 tracking-widest uppercase animate-pulse" role="status">{text}</p>
    </Frame>
  )
}

interface EmptyProps {
  text: string
  hint?: ReactNode
}

export function EmptyState({ text, hint }: EmptyProps) {
  return (
    <Frame>
      <p className="font-mono text-xs text-gray-600 tracking-widest uppercase">{text}</p>
      {hint && <p className="font-mono text-xs text-gray-700 max-w-md text-center">{hint}</p>}
    </Frame>
  )
}

interface ErrorProps {
  text: string
  detail?: string
  onRetry?: () => void
}

export function ErrorState({ text, detail, onRetry }: ErrorProps) {
  return (
    <Frame>
      <p className="font-mono text-xs text-rose-400 tracking-widest uppercase" role="alert">{text}</p>
      {detail && <p className="font-mono text-xs text-gray-600 max-w-md text-center break-all">{detail}</p>}
      {onRetry && <Button onClick={onRetry}>retry</Button>}
    </Frame>
  )
}
