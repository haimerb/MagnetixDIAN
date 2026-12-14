import { expect, test } from './fixtures'
import { loginAdmin, mockApi } from './helpers'

test.describe('Reintentos de transmisión', () => {
  test.beforeEach(async ({ page }) => {
    await mockApi(page)
    await loginAdmin(page)
  })

  test('el administrador accede al panel de envíos', async ({ page }) => {
    await page.goto('/app/admin')
    await page.getByRole('tab', { name: 'Envíos' }).click()
    await expect(page.getByRole('heading', { name: 'Envíos de facturas', exact: true, level: 1 })).toBeVisible()
  })
})