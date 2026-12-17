import { ReactNode } from 'react'

export function Hint({ children, className = '' }: { children: ReactNode, className?: string }) {
  return <p className={`font-mono text-xs text-gray-600 ${className}`}>{children}</p>
}

export function CodeBlock({ children, className = '' }: { children: ReactNode, className?: string }) {
  return (
    <pre className={`bg-gray-900 border border-gray-800 rounded p-3 font-mono text-xs text-gray-300 whitespace-pre-wrap break-all ${className}`}>
      {children}
    </pre>
  )
}

export function LiveDot({ children }: { children: ReactNode }) {
  return (
    <div className="flex items-center gap-2 font-mono text-xs text-green-400">
      <div className="w-1.5 h-1.5 rounded-full bg-green-400 animate-pulse" />
      {children}
    </div>
  )
}

export function Footnote({ children, className = 'mt-3' }: { children: ReactNode, className?: string }) {
  return <p className={`font-mono text-[10px] text-gray-600 ${className}`}>{children}</p>
}
