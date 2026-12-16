import { describe, expect, it } from 'vitest'
import { findByPath, layout, shortName } from './flame'
import { FlameNode } from '../../types/profiling'

const tree: FlameNode = {
  name: 'all', value: 100, children: [
    { name: 'a.Main.run', value: 75, children: [
      { name: 'a.Service.slow', value: 50, children: [] },
      { name: 'a.Service.tiny', value: 0.05, children: [] },
    ] },
    { name: 'java.lang.Thread.run', value: 25, children: [] },
  ],
}

describe('layout', () => {
  it('splits each parent by sample count', () => {
    const rects = layout(tree)
    const byName = Object.fromEntries(rects.map(r => [r.node.name, r]))
    expect(byName.all).toMatchObject({ x: 0, width: 1, depth: 0 })
    expect(byName['a.Main.run']).toMatchObject({ x: 0, width: 0.75, depth: 1 })
    expect(byName['java.lang.Thread.run'].x).toBeCloseTo(0.75)
    expect(byName['a.Service.slow']).toMatchObject({ width: 0.5, depth: 2 })
  })

  it('drops slices too narrow to see', () => {
    expect(layout(tree).some(r => r.node.name === 'a.Service.tiny')).toBe(false)
  })

  it('handles an empty tree', () => {
    expect(layout({ name: 'all', value: 0, children: [] })).toEqual([])
  })
})

describe('findByPath', () => {
  it('walks the names', () => {
    expect(findByPath(tree, 'all;a.Main.run;a.Service.slow')?.value).toBe(50)
    expect(findByPath(tree, 'all;nope')).toBeNull()
  })
})

describe('shortName', () => {
  it('keeps class and method', () => {
    expect(shortName('com.example.OrderService.report')).toBe('OrderService.report')
    expect(shortName('all')).toBe('all')
  })
})
