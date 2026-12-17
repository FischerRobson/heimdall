import { ReactNode } from 'react'

const TONES = {
  sky: 'border-sky-700 text-sky-300',
  gray: 'border-gray-700 text-gray-500',
}

interface Props {
  tone: keyof typeof TONES
  title: string
  children: ReactNode
}

export function HeaderChip({ tone, title, children }: Props) {
  return <span className={`font-mono text-xs px-2 py-0.5 rounded border ${TONES[tone]}`} title={title}>{children}</span>
}
