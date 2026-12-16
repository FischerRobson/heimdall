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
