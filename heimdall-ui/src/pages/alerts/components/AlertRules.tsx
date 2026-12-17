import { SectionTitle } from '../../../components/ui/SectionTitle'
import { AlertRuleView } from '../../../types/alerts'
import { windowLength } from '../../../utils/time'

interface Props {
  rules: AlertRuleView[]
}

function unitSuffix(unit: string | null | undefined) {
  if (unit === '%') return '%'
  return unit ? ` ${unit}` : ''
}

export function AlertRules({ rules }: Props) {
  return (
    <section>
      <SectionTitle>Rules</SectionTitle>
      <table className="w-full font-mono text-xs">
        <tbody>
          {rules.map(rule => (
            <tr key={rule.key} className={`border-t border-gray-800/70 ${rule.enabled ? '' : 'opacity-40'}`}>
              <td className="py-1 pr-2 text-gray-300" title={`heimdall.alert.${rule.key}.threshold / .for / .enabled`}>{rule.key}</td>
              <td className="py-1 pr-2 text-gray-500">{rule.description}</td>
              <td className="py-1 pr-2 text-right text-gray-200">&gt; {rule.threshold}{unitSuffix(rule.unit)}</td>
              <td className="py-1 text-right text-gray-500">{rule.enabled ? `for ${windowLength(rule.forMs)}` : 'off'}</td>
            </tr>
          ))}
        </tbody>
      </table>
      <p className="mt-2 font-mono text-gray-600 text-[10px]">
        fires after staying above the threshold for the duration · resolves at 90% of it
      </p>
    </section>
  )
}
