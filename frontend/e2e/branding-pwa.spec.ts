import { type Page } from '@playwright/test'
import { expect, test } from './fixtures'
import { loginAdmin, token } from './helpers'
import { stubBranding } from './test-helpers'

const TOKEN = token()

const PERFIL = {
  id: 1,
  username: 'admin',
  nombre: 'Administrador',
  email: 'admin@example.com',
  roles: ['ROLE_ADMIN'],
  empresaId: 1,
  empresaNit: '900123456',
  empresaRazonSocial: 'MagnetixDIAN SAS',
}

test.describe('Identidad visual y PWA', () => {
  test.beforeEach(async ({ page }) => {
    await stubBranding(page)
  })

  test('guarda la marca y refleja el manifiesto PWA', async ({ page }) => {
    await loginAdmin(page)
    await page.goto('/app/empresa')
    await page.getByRole('tab', { name: 'Identidad visual' }).click()

    await expect(page.getByRole('heading', { name: 'Identidad visual' })).toBeVisible()
    await page.getByLabel('Nombre visible').fill('Marca E2E')
    await page.getByRole('button', { name: 'Guardar' }).click()

    await expect(page.getByText(/Marca actualizada/)).toBeVisible()
    await expect(page.getByText(/Marca E2E/).first()).toBeVisible()

    await expect(page.locator('link[rel="manifest"]').first()).toHaveAttribute('href', '/manifest.webmanifest')
    await expect(page.locator('meta[name="theme-color"]').first()).toHaveAttribute('content', '#1565c0')
  })
})