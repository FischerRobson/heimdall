import { expect, test } from './fixtures'

// one smoke test per page: it opens, shows its content and no error state

test('dashboard shows live metrics', async ({ authed: page }) => {
  await expect(page.getByText('Heap Memory')).toBeVisible()
  await expect(page.getByRole('alert')).toHaveCount(0)
})

test('pages are reachable by URL hash and survive a reload', async ({ authed: page }) => {
  await page.goto('./#/trace')
  await expect(page.getByText('Trace Viewer')).toBeVisible()
  await page.reload()
  await expect(page.getByText('Trace Viewer')).toBeVisible()
})

test('traces from the load generator are listed', async ({ authed: page }) => {
  await page.getByRole('button', { name: 'trace' }).click()
  await expect(page.getByText('Trace Viewer')).toBeVisible()
  await expect(page.getByText('/orders').first()).toBeVisible({ timeout: 15_000 })
})

test('bean graph renders nodes', async ({ authed: page }) => {
  await page.getByRole('button', { name: 'beans' }).click()
  await expect(page.locator('.react-flow__node').first()).toBeVisible({ timeout: 15_000 })
})

test('a thread dump can be captured', async ({ authed: page }) => {
  await page.getByRole('button', { name: 'threads' }).click()
  await page.getByRole('button', { name: 'capture dump' }).click()
  await expect(page.getByText(/RUNNABLE/).first()).toBeVisible({ timeout: 15_000 })
})

test('connections page opens', async ({ authed: page }) => {
  await page.getByRole('button', { name: 'conns' }).click()
  await expect(page.getByText('Connections', { exact: true })).toBeVisible()
})

test('docker page opens', async ({ authed: page }) => {
  await page.getByRole('button', { name: 'docker' }).click()
  await expect(page.getByRole('heading').first()).toBeVisible()
})

test('endpoints lists the demo routes and opens their traces', async ({ authed: page }) => {
  await page.getByRole('button', { name: 'endpoints' }).click()
  const row = page.getByRole('row', { name: /GET \/orders\/\{id\}/ })
  await expect(row).toBeVisible({ timeout: 15_000 })
  await row.click()
  await expect(page.getByText('Trace Viewer')).toBeVisible()
  await expect(page.getByRole('button', { name: 'GET /orders/{id} ✕' })).toBeVisible()
})

test('memory page lists pools and shows a collection after run gc', async ({ authed: page }) => {
  await page.getByRole('button', { name: 'run gc' }).click()
  await page.getByRole('button', { name: 'memory' }).click()
  await expect(page.getByText('Metaspace').first()).toBeVisible()
  await expect(page.getByText(/last \d+ collections/)).toBeVisible({ timeout: 15_000 })
})

test('threads page shows the top CPU threads', async ({ authed: page }) => {
  await page.getByRole('button', { name: 'threads' }).click()
  await expect(page.getByText('Top CPU threads · live')).toBeVisible()
})

test('the chart switches to the per-minute history', async ({ authed: page }) => {
  await page.getByRole('button', { name: '1h' }).click()
  await expect(page.getByRole('button', { name: '1h' })).toHaveAttribute('aria-pressed', 'true')
  await expect(page.locator('.recharts-surface').first()).toBeVisible()
})

test('traces can be filtered by duration and status class', async ({ authed: page }) => {
  await page.getByRole('button', { name: 'trace' }).click()
  await expect(page.getByText('/orders').first()).toBeVisible({ timeout: 15_000 })
  await page.getByLabel('slower than (ms)').fill('300')
  // only the slow report (400–900 ms) is that slow in the demo
  await expect(page.getByText('/orders/report').first()).toBeVisible({ timeout: 30_000 })
  await expect(page.getByText(/\/orders\/\d+/)).toHaveCount(0)
})

test('runtime page streams logs and lists config, jobs and caches', async ({ authed: page }) => {
  await page.getByRole('button', { name: 'runtime' }).click()
  await expect(page.getByRole('tab', { name: 'logs' })).toBeVisible()
  await expect(page.getByText('● live').last()).toBeVisible()
  await page.getByRole('tab', { name: 'config' }).click()
  await expect(page.getByText(/extensions \(\d+\)/)).toBeVisible()
  await page.getByRole('tab', { name: 'scheduler' }).click()
  await expect(page.getByText('LoadGenerator', { exact: false }).first()).toBeVisible()
  await page.getByRole('tab', { name: 'cache' }).click()
  await expect(page.getByText('order-summary')).toBeVisible()
})

test('profiling page samples CPU into a flame graph', async ({ authed: page }) => {
  await page.getByRole('button', { name: 'profiling' }).click()
  await page.getByRole('button', { name: 'start sampling' }).click()
  await expect(page.getByRole('img', { name: 'flame graph' })).toBeVisible({ timeout: 20_000 })
  await page.getByRole('button', { name: 'stop sampling' }).click()
})

test('app metrics page charts a demo meter', async ({ authed: page }) => {
  await page.getByRole('button', { name: 'metrics', exact: true }).click()
  await page.getByLabel('filter meters').fill('demo.orders.created')
  await page.getByRole('button', { name: /demo\.orders\.created/ }).click()
  await expect(page.getByText('Watching')).toBeVisible()
  await expect(page.getByText('per second')).toBeVisible()
})

test('diagnostics page takes a class histogram and shows JVM flags', async ({ authed: page }) => {
  await page.getByRole('button', { name: 'diagnostics' }).click()
  await page.getByRole('button', { name: 'capture', exact: true }).click()
  await expect(page.getByText('java.lang.String', { exact: true })).toBeVisible({ timeout: 20_000 })
  await page.getByRole('tab', { name: 'vm flags' }).click()
  await expect(page.getByText('MaxHeapSize')).toBeVisible()
})

test('errors page groups the demo failures and links to their traces', async ({ authed: page }) => {
  await page.getByRole('button', { name: 'errors' }).click()
  // the demo's load generator calls a failing endpoint
  await expect(page.getByText(/ at /).first()).toBeVisible({ timeout: 30_000 })
  await page.getByRole('row').nth(1).getByRole('button').first().click()
  await expect(page.getByRole('button', { name: /open \d+ traces/ }).first()).toBeVisible()
})

test('alerts page lists the rules', async ({ authed: page }) => {
  await page.getByRole('button', { name: 'alerts', exact: true }).click()
  await expect(page.getByText('endpoint-p95')).toBeVisible()
  await expect(page.getByText('heap', { exact: true })).toBeVisible()
})

test('the admin sees the incident bundle and the audit of their actions', async ({ authed: page }) => {
  await expect(page.getByRole('link', { name: 'incident bundle' })).toBeVisible()
  await page.getByRole('button', { name: 'runtime' }).click()
  await page.getByRole('tab', { name: 'audit' }).click()
  // the e2e login itself is audited
  await expect(page.getByText('/heimdall/api/auth/login').first()).toBeVisible()
})

test('one live socket feeds every page', async ({ authed: page }) => {
  const sockets: string[] = []
  page.on('websocket', ws => sockets.push(ws.url()))
  await page.reload()
  await expect(page.getByText('● live')).toBeVisible()
  await page.getByRole('button', { name: 'trace' }).click()
  // the demo's load generator keeps adding traces; they arrive without a reload
  await expect(page.getByText('/orders').first()).toBeVisible({ timeout: 15_000 })
  await page.getByRole('button', { name: 'endpoints' }).click()
  await page.getByRole('button', { name: 'errors' }).click()
  expect(sockets.filter(url => url.includes('/heimdall/ws/live'))).toHaveLength(1)
  await expect(page.getByText('connection to the application lost')).toHaveCount(0)
})

test('database page shows the catalog statements and the N+1 warning', async ({ authed: page }) => {
  await page.getByRole('button', { name: 'database' }).click()
  await expect(page.getByText('entities loaded')).toBeVisible()
  await expect(page.getByText(/from Product/).first()).toBeVisible({ timeout: 30_000 })
  await page.getByRole('button', { name: 'errors' }).click()
  await expect(page.getByText('N+1 query').first()).toBeVisible({ timeout: 30_000 })
})

test('health checks page lists the demo checks', async ({ authed: page }) => {
  await page.getByRole('button', { name: 'checks' }).click()
  await expect(page.getByText('warehouse')).toBeVisible()
  await expect(page.getByText('Database connections health check')).toBeVisible()
})

test('instances page compares the hub instances', async ({ authed: page }) => {
  await page.getByRole('button', { name: 'instances' }).click()
  await expect(page.getByRole('link', { name: 'self' })).toBeVisible()
  await expect(page.getByText('up', { exact: true })).toBeVisible({ timeout: 15_000 })
})
