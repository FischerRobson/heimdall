import { Background, Controls, ReactFlow } from '@xyflow/react'
import '@xyflow/react/dist/style.css'
import { useFeature } from '../../hooks/useFeatures'
import { BeanGraphData } from '../../types/beans'
import { BeanDetailPanel } from './components/BeanDetailPanel'
import { BeanGraphToolbar } from './components/BeanGraphToolbar'
import { BeanNodeView } from './components/BeanNodeView'
import { useBeanGraph } from './useBeanGraph'
import { useBeanStats } from './useBeanStats'

const NODE_TYPES = { bean: BeanNodeView }

interface Props {
  data: BeanGraphData
}

export function BeansPage({ data }: Props) {
  const admin = useFeature('admin')
  const { statsById, slowThresholdMs, clear } = useBeanStats()
  const graph = useBeanGraph(data, statsById)

  return (
    <div className="bg-gray-900 border border-gray-700 rounded-xl col-span-2 h-[520px]">
      <BeanGraphToolbar graph={graph} slowThresholdMs={slowThresholdMs} onClearStats={admin ? clear : undefined} />
      <div className="relative h-[calc(100%-52px)]">
        <ReactFlow
          nodes={graph.nodes}
          edges={graph.edges}
          nodeTypes={NODE_TYPES}
          onNodesChange={graph.onNodesChange}
          onEdgesChange={graph.onEdgesChange}
          onNodeClick={(_, node) => graph.toggleFocus(node.id)}
          onPaneClick={graph.clearFocus}
          onNodeMouseEnter={(_, node) => graph.setHovered(node.id)}
          onNodeMouseLeave={() => graph.setHovered(null)}
          fitView
          fitViewOptions={{ padding: 0.3 }}
          proOptions={{ hideAttribution: true }}
          style={{ background: 'transparent' }}
        >
          <Background color="#1e2433" gap={20} size={1} />
          <Controls style={{ background: '#13161e', border: '1px solid #1e2433', borderRadius: '8px' }} />
        </ReactFlow>
        {!graph.focusedBean && !graph.search && (
          <div className="absolute bottom-3 left-1/2 -translate-x-1/2 font-mono text-xs text-gray-600 pointer-events-none">
            click a bean to focus · drag to explore
          </div>
        )}
        {graph.focusedBean && graph.connections && (
          <BeanDetailPanel bean={graph.focusedBean} connections={graph.connections} stats={statsById.get(graph.focusedBean.id)} />
        )}
      </div>
    </div>
  )
}
