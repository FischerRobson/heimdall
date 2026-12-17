export function dashboardUrl(instance: { url: string }): string {
  return `${instance.url.replace(/\/+$/, '')}/heimdall/`
}

export function worstIndex(values: (number | null)[]): number | null {
  let worst: number | null = null
  let count = 0
  values.forEach((v, i) => {
    if (v == null) return
    count++
    if (worst == null || v > (values[worst] as number)) worst = i
  })
  return count >= 2 ? worst : null
}
