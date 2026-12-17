import { Button } from '../../../components/ui/Button'
import { TableRow } from '../../../components/ui/Table'
import { LocalJvm } from '../../../types/standalone'

interface Props {
  jvm: LocalJvm
  canWatch: boolean
  attaching: boolean
  disabled: boolean
  onWatch: (pid: string) => void
}

export function JvmRow({ jvm, canWatch, attaching, disabled, onWatch }: Props) {
  return (
    <TableRow>
      <td className="py-1.5 pr-3 text-gray-500">{jvm.pid}</td>
      <td className="py-1.5 pr-3 text-gray-200 break-all">{jvm.name}</td>
      <td className="py-1.5 text-right">
        {jvm.current === 'true'
          ? <span className="text-green-400">watching</span>
          : canWatch && (
            <Button size="xs" onClick={() => onWatch(jvm.pid)} disabled={disabled}>
              {attaching ? 'attaching…' : 'watch'}
            </Button>
          )}
      </td>
    </TableRow>
  )
}
