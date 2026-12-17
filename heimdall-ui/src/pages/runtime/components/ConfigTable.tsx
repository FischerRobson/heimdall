import { CopyButton } from '../../../components/CopyButton'
import { TableRow } from '../../../components/ui/Table'
import { ConfigProperty } from '../../../types/runtime'

interface Props {
  properties: ConfigProperty[]
}

function sourceName(source: string) {
  return source.replace(/ ?\[?source=[^\]]*\]?/, '').slice(0, 40)
}

export function ConfigTable({ properties }: Props) {
  return (
    <div className="max-h-[30rem] overflow-y-auto">
      <table className="w-full font-mono text-xs">
        <tbody>
          {properties.map(property => (
            <TableRow key={property.name} className="align-top">
              <td className="py-1 pr-3 text-gray-300 break-all w-2/5">{property.name}</td>
              <td className={`py-1 pr-3 break-all ${property.masked ? 'text-amber-400/80' : 'text-gray-200'}`}>
                {property.value}
                {!property.masked && <CopyButton text={property.value} />}
              </td>
              <td className="py-1 text-gray-600 whitespace-nowrap" title={`ordinal ${property.ordinal}`}>
                {sourceName(property.source)}
              </td>
            </TableRow>
          ))}
        </tbody>
      </table>
    </div>
  )
}
