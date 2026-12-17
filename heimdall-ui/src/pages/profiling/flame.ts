import { FlameNode } from '../../types/profiling'

/** One rectangle of the icicle chart; x and width are fractions of the zoomed root (0..1). */
export interface FlameRect {
  node: FlameNode
  path: string
  depth: number
  x: number
  width: number
}

/**
 * Lays the tree out top-down from {@code root}: each child gets a slice of its
 * parent's width proportional to its samples. Slices narrower than {@code minWidth}
 * are dropped (with their subtree) — they would be invisible anyway.
 */
export function layout(root: FlameNode, minWidth = 0.001, rootPath = root.name): FlameRect[] {
  const rects: FlameRect[] = []
  if (root.value <= 0) return rects
  const walk = (node: FlameNode, path: string, depth: number, x: number, width: number) => {
    rects.push({ node, path, depth, x, width })
    let offset = x
    for (const child of node.children) {
      const w = width * (child.value / node.value)
      if (w >= minWidth) walk(child, `${path};${child.name}`, depth + 1, offset, w)
      offset += w
    }
  }
  walk(root, rootPath, 0, 0, 1)
  return rects
}

/** The node at a path of names joined by ';' (as {@link FlameRect.path}), or null. */
export function findByPath(root: FlameNode, path: string): FlameNode | null {
  const names = path.split(';')
  if (names[0] !== root.name) return null
  let node: FlameNode | undefined = root
  for (const name of names.slice(1)) {
    node = node.children.find(c => c.name === name)
    if (!node) return null
  }
  return node
}

/** "com.example.demo.OrderService.report" → "OrderService.report" */
export function shortName(frame: string): string {
  const parts = frame.split('.')
  return parts.length > 2 ? parts.slice(-2).join('.') : frame
}

/** A stable color per class/package, warm hues for app code, cool for the JDK. */
export function frameColor(frame: string): string {
  let hash = 0
  for (let i = 0; i < frame.length; i++) hash = (hash * 31 + frame.charCodeAt(i)) | 0
  const jdk = /^(java|javax|jdk|sun|com\.sun)\./.test(frame)
  const framework = /^(io\.(quarkus|vertx|netty|smallrye)|org\.(jboss|eclipse))\./.test(frame)
  const hue = jdk ? 200 + (Math.abs(hash) % 30) : framework ? 260 + (Math.abs(hash) % 30) : 10 + (Math.abs(hash) % 40)
  return `hsl(${hue} 55% ${42 + (Math.abs(hash >> 3) % 12)}%)`
}

/**
 * The frame to focus after an arrow key, or null when there is nowhere to go.
 * {@code rects} is in the depth-first order {@link layout} produces: up = parent,
 * down = first child, left/right = previous/next sibling.
 */
export function neighbour(rects: FlameRect[], index: number, key: 'ArrowUp' | 'ArrowDown' | 'ArrowLeft' | 'ArrowRight'): number | null {
  const cur = rects[index]
  if (!cur) return null
  if (key === 'ArrowDown') return rects[index + 1]?.depth === cur.depth + 1 ? index + 1 : null
  if (key === 'ArrowUp') {
    for (let i = index - 1; i >= 0; i--) if (rects[i].depth === cur.depth - 1) return i
    return null
  }
  const step = key === 'ArrowRight' ? 1 : -1
  for (let i = index + step; i >= 0 && i < rects.length; i += step) {
    if (rects[i].depth < cur.depth) return null
    if (rects[i].depth === cur.depth) return i
  }
  return null
}
