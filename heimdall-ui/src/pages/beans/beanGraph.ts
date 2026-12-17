import { Edge, MarkerType, Node, Position } from '@xyflow/react'
import { BeanEdge, BeanNode, BeanStats } from '../../types/beans'
import { simpleName } from '../../utils/format'
import { EDGE_COLORS, NodeColor, tint } from './beanColors'

const COLUMNS = 3
const H_GAP = 230
const V_GAP = 110

export interface Connections {
  children: string[]
  parents: string[]
  all: Set<string>
}

export interface BeanNodeData extends Record<string, unknown> {
  bean: BeanNode
  stats: BeanStats | undefined
  opacity: number
  roleColor: string
}

export interface GraphView {
  beans: BeanNode[]
  edges: BeanEdge[]
  focused: string | null
  search: string
  hovered: string | null
  colorOf: (bean: BeanNode) => NodeColor
  statsById: Map<string, BeanStats>
}

export function connectionsOf(id: string, edges: BeanEdge[]): Connections {
  const children = edges.filter(edge => edge.from === id).map(edge => edge.to)
  const parents = edges.filter(edge => edge.to === id).map(edge => edge.from)
  return { children, parents, all: new Set([id, ...children, ...parents]) }
}

export function packageOf(fullClass: string): string {
  return fullClass.split('.').slice(0, -1).join('.')
}

function matches(name: string, search: string) {
  return name.toLowerCase().includes(search.toLowerCase())
}

function nodeAppearance(bean: BeanNode, view: GraphView, connections: Connections | null) {
  const nodeColor = view.colorOf(bean)
  let opacity = 1
  let border = nodeColor.border
  let background = tint(nodeColor, 0.08)

  if (view.focused && connections) {
    const focused = bean.id === view.focused
    opacity = focused ? 1 : connections.all.has(bean.id) ? 0.85 : 0.12
    if (focused) background = tint(nodeColor, 0.18)
  }
  if (view.search) {
    const hit = matches(bean.name, view.search)
    opacity = hit ? 1 : 0.1
    if (hit) border = EDGE_COLORS.match
  }
  if (bean.id === view.hovered) {
    background = tint(nodeColor, 0.16)
    border = nodeColor.border
  }

  const roleColor = connections?.parents.includes(bean.id)
    ? EDGE_COLORS.dependent
    : connections?.children.includes(bean.id) ? EDGE_COLORS.dependency : nodeColor.text

  return { opacity, border, background, roleColor }
}

export function buildNodes(view: GraphView): Node<BeanNodeData>[] {
  const connections = view.focused ? connectionsOf(view.focused, view.edges) : null
  return view.beans.map((bean, index) => {
    const { opacity, border, background, roleColor } = nodeAppearance(bean, view, connections)
    return {
      id: bean.id,
      type: 'bean',
      position: { x: (index % COLUMNS) * H_GAP + 40, y: Math.floor(index / COLUMNS) * V_GAP + 40 },
      sourcePosition: Position.Right,
      targetPosition: Position.Left,
      data: { bean, stats: view.statsById.get(bean.id), opacity, roleColor },
      style: {
        background,
        border: `1.5px solid ${border}`,
        borderRadius: '8px',
        padding: '10px 14px',
        width: 200,
        cursor: 'pointer',
        transition: 'opacity 0.2s, background 0.15s',
        opacity,
      },
    }
  })
}

function edgeAppearance(edge: BeanEdge, view: GraphView, connections: Connections | null) {
  let opacity = 1
  let stroke = EDGE_COLORS.idle
  let animated = false

  if (view.focused && connections) {
    const connected = connections.all.has(edge.from) && connections.all.has(edge.to)
    opacity = connected ? 1 : 0.05
    if (connected) {
      if (edge.from === view.focused) stroke = EDGE_COLORS.dependency
      else if (edge.to === view.focused) stroke = EDGE_COLORS.dependent
      else stroke = EDGE_COLORS.indirect
      animated = true
    }
  }
  if (view.search) {
    const hit = matches(simpleName(edge.from), view.search) || matches(simpleName(edge.to), view.search)
    opacity = hit ? 1 : 0.05
  }

  return { opacity, stroke, animated }
}

export function buildEdges(view: GraphView, visible: Set<string>): Edge[] {
  const connections = view.focused ? connectionsOf(view.focused, view.edges) : null
  return view.edges
    .filter(edge => visible.has(edge.from) && visible.has(edge.to))
    .map((edge, index) => {
      const { opacity, stroke, animated } = edgeAppearance(edge, view, connections)
      return {
        id: `${edge.from}-${edge.to}-${index}`,
        source: edge.from,
        target: edge.to,
        animated,
        style: { stroke, strokeWidth: 1.5, opacity },
        markerEnd: { type: MarkerType.ArrowClosed, color: stroke },
      }
    })
}
