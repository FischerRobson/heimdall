import { describe, expect, it } from 'vitest'
import { findByPath, layout, neighbour, shortName } from './flame'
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

describe('neighbour (keyboard navigation)', () => {
  const rects = layout(tree, 0.001)
  const idx = (name: string) => rects.findIndex(r => r.node.name === name)

  it('goes down to the first child and up to the parent', () => {
    expect(neighbour(rects, idx('all'), 'ArrowDown')).toBe(idx('a.Main.run'))
    expect(neighbour(rects, idx('a.Service.slow'), 'ArrowUp')).toBe(idx('a.Main.run'))
    expect(neighbour(rects, idx('all'), 'ArrowUp')).toBeNull()
  })

  it('moves between siblings but never out of the parent', () => {
    expect(neighbour(rects, idx('a.Main.run'), 'ArrowRight')).toBe(idx('java.lang.Thread.run'))
    expect(neighbour(rects, idx('java.lang.Thread.run'), 'ArrowLeft')).toBe(idx('a.Main.run'))
    expect(neighbour(rects, idx('a.Service.slow'), 'ArrowLeft')).toBeNull()
    expect(neighbour(rects, idx('java.lang.Thread.run'), 'ArrowRight')).toBeNull()
  })

  it('has no child to go down to on a leaf', () => {
    expect(neighbour(rects, idx('java.lang.Thread.run'), 'ArrowDown')).toBeNull()
  })
})
