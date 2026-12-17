import { methodTone } from '../../utils/colors'

interface Props {
  method: string
  className?: string
}

export function HttpMethod({ method, className = '' }: Props) {
  return <span className={`font-mono text-xs font-medium ${methodTone(method).text} ${className}`}>{method}</span>
}
