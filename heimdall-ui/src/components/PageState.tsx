import type { ReactNode } from 'react'

/**
 * Shared loading / empty / error states, so every page says the same thing the same
 * way. Each one fills the content area with a short monospace message.
 */

function Frame({ children }: { children: ReactNode }) {
  return <div className="flex flex-col items-center justify-center gap-3 h-64">{children}</div>
}

export function LoadingState({ text = 'loading…' }: { text?: string }) {
  return (
    <Frame>
      <p className="font-mono text-xs text-gray-600 tracking-widest uppercase animate-pulse" role="status">
        {text}
      </p>
    </Frame>
  )
}

export function EmptyState({ text, hint }: { text: string, hint?: ReactNode }) {
  return (
    <Frame>
      <p className="font-mono text-xs text-gray-600 tracking-widest uppercase">{text}</p>
      {hint && <p className="font-mono text-xs text-gray-700 max-w-md text-center">{hint}</p>}
    </Frame>
  )
}

export function ErrorState({ text, detail, onRetry }: { text: string, detail?: string, onRetry?: () => void }) {
  return (
    <Frame>
      <p className="font-mono text-xs text-rose-400 tracking-widest uppercase" role="alert">{text}</p>
      {detail && <p className="font-mono text-xs text-gray-600 max-w-md text-center break-all">{detail}</p>}
      {onRetry && (
        <button
          onClick={onRetry}
          className="font-mono text-xs tracking-widest uppercase px-3 py-1.5 rounded border border-gray-800 text-gray-400 hover:text-gray-200 hover:border-gray-600 transition-colors"
        >
          retry
        </button>
      )}
    </Frame>
  )
}
