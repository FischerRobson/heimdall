import { defineConfig, devices } from '@playwright/test'

/**
 * Smoke tests against a running Heimdall: the demo app, started by the CI job (or by
 * hand) with heimdall.enabled=true, heimdall.auth.token=$HEIMDALL_TOKEN and the load
 * generator on. See e2e/README.md.
 */
export default defineConfig({
  testDir: './e2e',
  fullyParallel: true,
  forbidOnly: !!process.env.CI,
  retries: process.env.CI ? 1 : 0,
  reporter: process.env.CI ? [['github'], ['html', { open: 'never' }]] : 'list',
  use: {
    baseURL: process.env.HEIMDALL_URL ?? 'http://localhost:8080/heimdall/',
    trace: 'retain-on-failure',
  },
  projects: [{ name: 'chromium', use: { ...devices['Desktop Chrome'] } }],
})
