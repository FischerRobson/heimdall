import { expect, test } from '@playwright/test'
import { login } from './fixtures'

test('asks for the token and refuses a wrong one', async ({ page }) => {
  await page.goto('./')
  await page.getByLabel('access token').fill('wrong')
  await page.getByRole('button', { name: 'enter' }).click()
  await expect(page.getByRole('alert')).toHaveText('wrong token')
})

test('the right token opens the live dashboard', async ({ page }) => {
  await login(page)
  await expect(page.getByText('Heap Memory')).toBeVisible()
})

test('the API refuses requests without a session', async ({ request }) => {
  const res = await request.get('api/metrics')
  expect(res.status()).toBe(401)
})
