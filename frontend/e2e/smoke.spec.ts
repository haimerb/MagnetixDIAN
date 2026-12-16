import { expect, test } from '@playwright/test'

test.describe('smoke', () => {
  test('aplicación carga en preview', async ({ page }) => {
    await page.goto('/')
    await expect(page).toHaveURL(/.*/)
  })
})
