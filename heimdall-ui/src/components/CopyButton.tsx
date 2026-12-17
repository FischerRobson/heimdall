import { MouseEvent } from 'react'
import { CopyState, useClipboard } from '../hooks/useClipboard'

const STYLES: Record<CopyState, string> = {
  idle: 'border-gray-700 text-gray-500 hover:border-gray-500 hover:text-gray-300 hover:bg-white/5',
  copied: 'border-green-700 text-green-400',
  failed: 'border-red-800 text-red-400',
}

interface Props {
  text: string
  label?: string
  className?: string
}

export function CopyButton({ text, label = 'copy', className = '' }: Props) {
  const { state, copy } = useClipboard()

  const onClick = (event: MouseEvent) => {
    event.stopPropagation()
    copy(text)
  }

  return (
    <button
      type="button"
      onClick={onClick}
      title="copy to clipboard"
      className={`font-mono text-xs px-2 py-0.5 rounded border transition-colors shrink-0 ${STYLES[state]} ${className}`}
    >
      {state === 'idle' ? label : state}
    </button>
  )
}
