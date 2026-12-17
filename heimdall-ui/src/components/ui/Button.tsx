import { AnchorHTMLAttributes, ButtonHTMLAttributes } from 'react'

export type ButtonVariant = 'primary' | 'secondary' | 'danger' | 'destructive' | 'info' | 'warning' | 'quiet'
export type ButtonSize = 'xs' | 'sm' | 'md' | 'lg'

const VARIANTS: Record<ButtonVariant, string> = {
  primary: 'border-green-400 text-green-400 bg-green-400/5 hover:bg-green-400/10',
  secondary: 'border-gray-700 text-gray-400 hover:border-gray-500 hover:text-gray-200 hover:bg-white/5',
  danger: 'border-rose-500 text-rose-400 bg-rose-400/5 hover:bg-rose-400/10',
  destructive: 'border-gray-700 text-gray-400 hover:border-rose-400 hover:text-rose-400 hover:bg-rose-400/5',
  info: 'border-sky-500 text-sky-400 bg-sky-400/5 hover:bg-sky-400/10',
  warning: 'border-gray-700 text-gray-400 hover:border-amber-400 hover:text-amber-400 hover:bg-amber-400/5',
  quiet: 'border-transparent text-gray-600 hover:text-gray-300 hover:bg-white/5',
}

const SIZES: Record<ButtonSize, string> = {
  xs: 'text-xs px-2 py-0.5',
  sm: 'text-xs px-2.5 py-1',
  md: 'text-xs px-3 py-1.5',
  lg: 'text-xs px-3 py-2',
}

interface Style {
  variant?: ButtonVariant
  size?: ButtonSize
  caps?: boolean
  className?: string
}

export function buttonClass({ variant = 'secondary', size = 'md', caps = size !== 'xs', className = '' }: Style = {}) {
  const letters = caps ? 'tracking-widest uppercase' : ''
  return `font-mono rounded border transition-colors disabled:opacity-40 disabled:cursor-not-allowed ${VARIANTS[variant]} ${SIZES[size]} ${letters} ${className}`
}

type ButtonProps = Style & ButtonHTMLAttributes<HTMLButtonElement>

export function Button({ variant, size, caps, className, type = 'button', ...rest }: ButtonProps) {
  return <button type={type} className={buttonClass({ variant, size, caps, className })} {...rest} />
}

type LinkProps = Style & AnchorHTMLAttributes<HTMLAnchorElement>

export function ButtonLink({ variant, size, caps, className, ...rest }: LinkProps) {
  return <a target="_blank" rel="noopener noreferrer" className={buttonClass({ variant, size, caps, className })} {...rest} />
}
