import { Handle, Node, NodeProps, Position } from '@xyflow/react'
import { formatMs, plural } from '../../../utils/format'
import { healthColor } from '../beanColors'
import { BeanNodeData, packageOf } from '../beanGraph'

export function BeanNodeView({ data }: NodeProps<Node<BeanNodeData>>) {
  const { bean, stats, opacity, roleColor } = data

  return (
    <div className="text-left font-mono" style={{ opacity }}>
      <Handle type="target" position={Position.Left} />
      <div className="text-xs font-medium mb-[3px] text-slate-200">{bean.name}</div>
      <div className="text-[9px] tracking-[1px] uppercase" style={{ color: roleColor }}>{bean.scope}</div>
      <div className="text-[8px] mt-0.5 text-slate-600">{packageOf(bean.fullClass)}</div>
      {stats && (
        <div className="text-[9px] mt-1" style={{ color: healthColor(stats.health).text }}>
          {plural(stats.calls, 'call')} · avg {formatMs(stats.avgMs)}
          {stats.errors > 0 && ` · ${stats.errors} err`}
        </div>
      )}
      <Handle type="source" position={Position.Right} />
    </div>
  )
}
