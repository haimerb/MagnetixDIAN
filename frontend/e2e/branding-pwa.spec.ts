import { type Page } from '@playwright/test'
import { expect, test } from './fixtures'
import { loginAdmin, mockApi } from './helpers'

test.describe('Identidad visual y PWA', () => {
  test.beforeEach(async ({ page }) => {
    // Register test-specific routes FIRST
    await page.route('**/api/empresas/1/branding', (route) => {
      if (route.request().method() === 'PUT') {
        const solicitud = route.request().postDataJSON() as Record<string, unknown>
        return route.fulfill({
          status: 200,
          contentType: 'application/json',
          body: JSON.stringify({ 
            empresaId: 1, 
            publicSlug: 'magnetixdian', 
            displayName: 'MagnetixDIAN', 
            logoUrl: null, 
            primaryColor: '#1565c0', 
            accentColor: '#ef6c00', 
            fontFamily: 'Inter', 
            invoiceFooter: null, 
            whatsappNumber: null, 
            whatsappTemplate: null, 
            pwaThemeColor: '#1565c0', 
            pwaBackgroundColor: '#ffffff',
            ...solicitud 
          }),
        })
      }
      return route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify({ 
        empresaId: 1, 
        publicSlug: 'magnetixdian', 
        displayName: 'MagnetixDIAN', 
        logoUrl: null, 
        primaryColor: '#1565c0', 
        accentColor: '#ef6c00', 
        fontFamily: 'Inter', 
        invoiceFooter: null, 
        whatsappNumber: null, 
        whatsappTemplate: null, 
        pwaThemeColor: '#1565c0', 
        pwaBackgroundColor: '#ffffff'
      }) })
    })
    await page.route('**/api/empresas/1/suscripcion', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify({ estado: 'ACTIVA', plan: { codigo: 'BASICO', nombre: 'Básico', precioMensual: 99000, moneda: 'COP', limiteFacturasMes: 50, limiteUsuarios: 1 }, proveedor: 'SIMULADO', referenciaExterna: 'PAY-E2E-001', periodoInicio: '2026-11-01', periodoFin: '2026-11-30', uso: { facturasMes: 0, facturasRestantes: 50, facturasExcedidas: false, usuarios: 1, usuariosRestantes: 1, usuariosExcedidos: false } }) }))
    await page.route('**/api/empresas/1/integraciones', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify([]) }))
    // THEN call mockApi for global routes
    await mockApi(page)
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