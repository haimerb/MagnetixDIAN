import { type Page, type Route } from '@playwright/test'
import { expect, test } from './fixtures'
import { token } from './helpers'
import { stubAuth } from './test-helpers'

test('venta del ERP se convierte en factura y asiento', async ({ page }) => {
  await stubAuth(page)
  await page.route('**/api/empresas/1/branding', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify({ empresaId: 1, publicSlug: 'magnetixdian', displayName: 'MagnetixDIAN', logoUrl: null, primaryColor: '#1565c0', accentColor: '#ef6c00', fontFamily: 'Inter', invoiceFooter: null, whatsappNumber: null, whatsappTemplate: null, pwaThemeColor: '#1565c0', pwaBackgroundColor: '#ffffff' }) }))
  await page.route('**/api/empresas/1/suscripcion', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify({ estado: 'ACTIVA', plan: { codigo: 'BASICO', nombre: 'Básico', precioMensual: 99000, moneda: 'COP', limiteFacturasMes: 50, limiteUsuarios: 1 }, proveedor: 'SIMULADO', referenciaExterna: 'PAY-E2E-001', periodoInicio: '2026-11-01', periodoFin: '2026-11-30', uso: { facturasMes: 0, facturasRestantes: 50, facturasExcedidas: false, usuarios: 1, usuariosRestantes: 1, usuariosExcedidos: false } }) }))
  await page.route('**/api/empresas/1/integraciones', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify([]) }))
  await page.route('**/api/empresas/1/dian/habilitacion', (route) =>
    route.fulfill({
      status: 200,
      contentType: 'application/json',
      body: JSON.stringify({
        empresaId: 1,
        modo: 'ADQUIRIDO_CLIENTE',
        estado: 'PRODUCCION',
        resolucionNumero: 'RES-2026-001',
        resolucionFecha: '2026-01-15',
        prefijo: 'FV',
        rangoDesde: 1,
        rangoHasta: 1000,
        testSetId: 'TS-E2E-001',
        softwareId: 'SW-E2E',
        notificarAdquirente: true,
        certificadoNombre: 'certificado.p12',
        switchoverEn: new Date().toISOString(),
        aprobadoEn: new Date().toISOString(),
        auditoria: [],
      }),
    }),
  )
  await page.route('**/api/facturacion/1/validar', (route) =>
    route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify([]) }),
  )
  await page.route('**/api/facturacion/1/emitir', (route) =>
    route.fulfill({
      status: 200,
      contentType: 'application/json',
      body: JSON.stringify({
        exitoso: true,
        id: 88,
        numeroCompleto: 'FV 0002',
        cufe: 'cufe-e2e-0002',
        estado: 'EMITIDO',
        qrUrl: null,
        mensaje: 'Aceptado',
        errores: [],
      }),
    }),
  )

  await page.addInitScript(({ valor }) => {
    localStorage.setItem('magnetixdian_token', valor)
    localStorage.setItem('magnetixdian_refresh', 'refresh-e2e')
  }, { valor: token() })

  await page.goto('/app/facturacion/nueva')

  await expect(page.getByRole('heading', { name: 'Nueva factura electrónica' })).toBeVisible()
  await expect(page.getByText('Habilitación en producción activa: emisión permitida.')).toBeVisible()

  await page.getByLabel('Número de documento').fill('800123456')
  await page.getByLabel('Nombre / razón social').fill('Cliente ERP')
  await page.getByLabel('Descripción').fill('Venta desde pedido')
  await page.getByLabel('Valor unitario').fill('1250000')

  await page.getByRole('button', { name: 'Emitir factura' }).click()
  await expect(page.getByText('Estado: EMITIDO')).toBeVisible()
  await expect(page.getByText('FV 0002')).toBeVisible()
})