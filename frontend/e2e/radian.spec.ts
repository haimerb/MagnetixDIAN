import { type Page } from '@playwright/test'
import { expect, test } from './fixtures'
import { loginAdmin } from './helpers'
import { stubAuth } from './test-helpers'

const BRANDING = {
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
}

const DOCUMENTO = {
  id: 77,
  empresaId: 1,
  direccion: 'RECIBIDO',
  tipoDocumento: '01',
  cufeCude: 'CUFE-E2E-77',
  consecutivo: 'RC 1001',
  nitContraparte: '900123456',
  razonSocialContraparte: 'Proveedor E2E',
  fecha: '2026-11-20',
  subtotal: 100000,
  impuestos: 19000,
  retenciones: 0,
  total: 119000,
  estadoRadian: 'RECIBIDO',
  estadoCausacion: 'PENDIENTE',
  estadoContabilizacion: 'PENDIENTE',
  asientoContableId: null,
  createdAt: '2026-11-20T10:00:00Z',
}

test.describe('Asentar facturación', () => {
  test.beforeEach(async ({ page }) => {
    await stubAuth(page)
    await page.route('**/api/empresas/1/branding', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify(BRANDING) }))
    await page.route('**/api/empresas/1/radian/documentos', (route) => {
      if (route.request().method() !== 'GET') return route.continue()
      return route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify([DOCUMENTO]) })
    })
    await page.route('**/api/empresas/1/suscripcion', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify({ estado: 'ACTIVA', plan: { codigo: 'BASICO', nombre: 'Básico', precioMensual: 99000, moneda: 'COP', limiteFacturasMes: 50, limiteUsuarios: 1 }, proveedor: 'SIMULADO', referenciaExterna: 'PAY-E2E-001', periodoInicio: '2026-11-01', periodoFin: '2026-11-30', uso: { facturasMes: 0, facturasRestantes: 50, facturasExcedidas: false, usuarios: 1, usuariosRestantes: 1, usuariosExcedidos: false } }) }))
    await page.route('**/api/empresas/1/integraciones', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify([]) }))
  })

  test('trae documentos de la DIAN con token', async ({ page }) => {
    await page.route('**/api/empresas/1/dian/documentos/token', (route) =>
      route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          origen: 'TOKEN',
          archivo: '',
          documentos: 1,
          mensaje: '1 documento traído de la DIAN.',
          registros: [DOCUMENTO],
        }),
      }),
    )

    await loginAdmin(page)
    await page.goto('/app/contabilidad/asentar-facturacion')

    await expect(page.getByRole('heading', { name: 'Asentar la facturación' })).toBeVisible()
    await page.getByRole('button', { name: 'Traer de la DIAN' }).click()
    await page.getByLabel('Token o enlace de la DIAN').fill('token-e2e')
    await page.getByRole('button', { name: 'Traer documentos' }).click()

    await expect(page.getByText('1 documento(s) traídos de la DIAN.')).toBeVisible()
    await expect(page.getByRole('cell', { name: 'RC 1001' })).toBeVisible()
  })

  test('causa un documento desde la bandeja', async ({ page }) => {
    let causado = false
    await page.route('**/api/empresas/1/radian/documentos/77/causar', (route) => {
      causado = true
      return route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          documentoId: 77,
          causacionId: 88,
          estado: 'CAUSADA',
          fechaCausacion: '2026-11-21',
          total: 119000,
          mensaje: 'Documento RC 1001 causado.',
        }),
      })
    })

    await loginAdmin(page)
    await page.goto('/app/contabilidad/asentar-facturacion')

    await expect(page.getByRole('heading', { name: 'Asentar la facturación' })).toBeVisible()
    await expect(page.getByRole('cell', { name: 'RC 1001' })).toBeVisible()
    await page.getByRole('button', { name: 'Causar' }).click()
    await page.getByRole('button', { name: 'Confirmar' }).click()

    await expect(page.getByText('Documento RC 1001 causado.')).toBeVisible()
    expect(causado).toBe(true)
  })
})