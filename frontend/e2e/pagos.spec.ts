import { expect, test } from './fixtures'
import { loginAdmin } from './helpers'
import { stubAuth } from './test-helpers'

test.describe('Pagos con pasarela simulada', () => {
  test('activa un plan y muestra el comprobante', async ({ page }) => {
    await stubAuth(page)
    await page.route('**/api/planes', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify([{ id: 1, codigo: 'BASICO', nombre: 'Básico', descripcion: 'Plan inicial', precioMensual: 99000, moneda: 'COP', limiteFacturasMes: 50, limiteUsuarios: 1, orden: 1 }, { id: 2, codigo: 'PRO', nombre: 'Profesional', descripcion: 'Plan profesional', precioMensual: 199000, moneda: 'COP', limiteFacturasMes: 500, limiteUsuarios: 5, orden: 2 }]) }))
    await page.route('**/api/empresas/1/suscripcion', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify({ id: 1, empresaId: 1, plan: { id: 1, codigo: 'BASICO', nombre: 'Básico', descripcion: 'Plan inicial', precioMensual: 99000, moneda: 'COP', limiteFacturasMes: 50, limiteUsuarios: 1, orden: 1 }, estado: 'ACTIVA', proveedor: 'SIMULADO', referenciaExterna: 'PAY-E2E-001', periodoInicio: '2026-11-01', periodoFin: '2026-11-30', uso: { facturasMes: 0, facturasRestantes: 50, facturasExcedidas: false, usuarios: 1, usuariosRestantes: 1, usuariosExcedidos: false } }) }))
    await page.route('**/api/empresas/1/pagos/checkout', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify({ id: 1, referencia: 'PAY-E2E-001', proveedor: 'SIMULADO', planCodigo: 'BASICO', monto: 99000, moneda: 'COP', estado: 'APROBADO', url: null }) }))
    await page.route('**/api/empresas/1/branding', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify({ empresaId: 1, publicSlug: 'magnetixdian', displayName: 'MagnetixDIAN', logoUrl: null, primaryColor: '#1565c0', accentColor: '#ef6c00', fontFamily: 'Inter', invoiceFooter: null, whatsappNumber: null, whatsappTemplate: null, pwaThemeColor: '#1565c0', pwaBackgroundColor: '#ffffff' }) }))
    await page.route('**/api/empresas/1/integraciones', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify([]) }))

    await loginAdmin(page)
    await page.goto('/app/suscripcion')

    await expect(page.getByText('Planes disponibles')).toBeVisible()

    const botones = page.getByRole('button', { name: 'Cambiar a este plan' })
    await botones.first().waitFor({ state: 'visible' })
    const total = await botones.count()
    let cambioRealizado = false
    for (let i = 0; i < total; i += 1) {
      const boton = botones.nth(i)
      if (await boton.isEnabled()) {
        await boton.click()
        cambioRealizado = true
        break
      }
    }

    expect(cambioRealizado).toBe(true)
    await expect(page.getByRole('alert').filter({ hasText: 'Pago aprobado. Plan' })).toContainText('Pago aprobado. Plan')
    await expect(page.getByText('Proveedor: SIMULADO')).toBeVisible()
  })
})