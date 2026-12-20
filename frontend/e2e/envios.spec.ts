import { expect, test } from './fixtures'
import { loginAdmin, mockApi } from './helpers'

test.describe('Reintentos de transmisión', () => {
  test.beforeEach(async ({ page }) => {
    await page.route('**/api/empresas/1/branding', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify({ empresaId: 1, publicSlug: 'magnetixdian', displayName: 'MagnetixDIAN', logoUrl: null, primaryColor: '#1565c0', accentColor: '#ef6c00', fontFamily: 'Inter', invoiceFooter: null, whatsappNumber: null, whatsappTemplate: null, pwaThemeColor: '#1565c0', pwaBackgroundColor: '#ffffff' }) }))
    await page.route('**/api/empresas/1/suscripcion', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify({ estado: 'ACTIVA', plan: { codigo: 'BASICO', nombre: 'Básico', precioMensual: 99000, moneda: 'COP', limiteFacturasMes: 50, limiteUsuarios: 1 }, proveedor: 'SIMULADO', referenciaExterna: 'PAY-E2E-001', periodoInicio: '2026-11-01', periodoFin: '2026-11-30', uso: { facturasMes: 0, facturasRestantes: 50, facturasExcedidas: false, usuarios: 1, usuariosRestantes: 1, usuariosExcedidos: false } }) }))
    await page.route('**/api/empresas/1/integraciones', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify([]) }))
    await mockApi(page)
    await loginAdmin(page)
  })

  test('el administrador accede al panel de envíos', async ({ page }) => {
    await page.goto('/app/admin')
    await page.getByRole('tab', { name: 'Administración' }).click()
    await page.getByRole('tab', { name: 'Reintentos' }).click()
    await expect(page.getByRole('heading', { name: 'Reintentos de transmisión', exact: true, level: 2 })).toBeVisible()
  })
})