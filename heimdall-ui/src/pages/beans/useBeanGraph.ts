import { useEdgesState, useNodesState } from '@xyflow/react'
import { useCallback, useEffect, useMemo, useState } from 'react'
import { useToggleSet } from '../../hooks/useToggleSet'
import { BeanGraphData, BeanNode, BeanStats } from '../../types/beans'
import { NO_STATS, healthColor, scopeColor } from './beanColors'
import { GraphView, buildEdges, buildNodes, connectionsOf } from './beanGraph'

export type ColorBy = 'health' | 'scope'

export function useBeanGraph(data: BeanGraphData, statsById: Map<string, BeanStats>) {
  const { nodes: beans, edges } = data
  const [focused, setFocused] = useState<string | null>(null)
  const [search, setSearch] = useState('')
  const [hovered, setHovered] = useState<string | null>(null)
  const [colorBy, setColorBy] = useState<ColorBy>('health')
  const hiddenScopes = useToggleSet<string>()

  const scopes = useMemo(() => [...new Set(beans.map(bean => bean.scope))], [beans])
  const visibleBeans = useMemo(() => beans.filter(bean => !hiddenScopes.has(bean.scope)), [beans, hiddenScopes])
  const visibleIds = useMemo(() => new Set(visibleBeans.map(bean => bean.id)), [visibleBeans])

  const colorOf = useCallback((bean: BeanNode) => {
    if (colorBy === 'scope') return scopeColor(bean.scope)
    const stats = statsById.get(bean.id)
    return stats ? healthColor(stats.health) : NO_STATS
  }, [colorBy, statsById])

  const view = useMemo<GraphView>(
    () => ({ beans: visibleBeans, edges, focused, search, hovered, colorOf, statsById }),
    [visibleBeans, edges, focused, search, hovered, colorOf, statsById],
  )

  const [nodes, setNodes, onNodesChange] = useNodesState(buildNodes(view))
  const [flowEdges, setEdges, onEdgesChange] = useEdgesState(buildEdges(view, visibleIds))

  useEffect(() => {
    setNodes(buildNodes(view))
    setEdges(buildEdges(view, visibleIds))
  }, [view, visibleIds, setNodes, setEdges])

  const focusedBean = useMemo(() => beans.find(bean => bean.id === focused) ?? null, [beans, focused])
  const connections = useMemo(() => (focused ? connectionsOf(focused, edges) : null), [focused, edges])

  const toggleFocus = useCallback((id: string) => setFocused(previous => (previous === id ? null : id)), [])
  const clearFocus = useCallback(() => setFocused(null), [])

  const reset = useCallback(() => {
    setFocused(null)
    setSearch('')
    hiddenScopes.clear()
  }, [hiddenScopes])

  return {
    nodes,
    edges: flowEdges,
    onNodesChange,
    onEdgesChange,
    scopes,
    hiddenScopes,
    search,
    setSearch,
    colorBy,
    setColorBy,
    setHovered,
    focusedBean,
    connections,
    toggleFocus,
    clearFocus,
    reset,
  }
}

export type BeanGraph = ReturnType<typeof useBeanGraph>
