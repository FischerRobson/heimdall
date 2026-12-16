import { expect, test as base, type Page } from '@playwright/test'

export const TOKEN = process.env.HEIMDALL_TOKEN ?? 'e2e-token'

/** Logs in through the dashboard's own form. */
export async function login(page: Page) {
  await page.goto('./')
  await page.getByLabel('access token').fill(TOKEN)
  await page.getByRole('button', { name: 'enter' }).click()
  await expect(page.getByText('● live')).toBeVisible()
}

/** A page that is already logged in. */
export const test = base.extend<{ authed: Page }>({
  authed: async ({ page }, use) => {
    await login(page)
    await use(page)
  },
})

export { expect }
