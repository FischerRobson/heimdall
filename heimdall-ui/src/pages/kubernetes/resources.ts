export function resources(values: Record<string, string>) {
  const entries = Object.entries(values)
  return entries.length === 0 ? '–' : entries.map(([key, value]) => `${key} ${value}`).join(' · ')
}
