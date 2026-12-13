import { type Page, type Route } from '@playwright/test'
import { expect, test } from './fixtures'
import { mockApi } from './helpers'

function token(): string {
  const cabecera = Buffer.from(JSON.stringify({ alg: 'none', typ: 'JWT' })).toString('base64')
  const carga = Buffer.from(JSON.stringify({
    sub: 'admin',
    roles: ['ROLE_ADMIN'],
    empresaId: 1,
  })).toString('base64')
  return `${cabecera}.${carga}.firma-e2e`
}

function responder(route: Route, cuerpo: unknown, estado = 200) {
  return route.fulfill({
    status: estado,
    contentType: 'application/json',
    body: JSON.stringify(cuerpo),
  })
}

async function preparar(page: Page) {
  await mockApi(page)
  await page.addInitScript(({ valor }) => {
    localStorage.setItem('magnetixdian_token', valor)
    localStorage.setItem('magnetixdian_refresh', 'refresh-e2e')
  }, { valor: token() })

  await page.route('**/api/**', async (route) => {
    const url = new URL(route.request().url())
    const ruta = url.pathname.replace(/^\/api/, '')
    const metodo = route.request().method()

    if (ruta === '/auth/me' && metodo === 'GET') {
      return responder(route, {
        id: 1,
        username: 'admin',
        nombre: 'Admin',
        email: 'admin@ejemplo.com',
        roles: ['ROLE_ADMIN'],
        empresaId: 1,
        empresaNit: '900123456',
        empresaRazonSocial: 'MagnetixDIAN SAS',
      })
    }
    if (ruta === '/auth/empresas' && metodo === 'GET') {
      return responder(route, [{ id: 1, razonSocial: 'MagnetixDIAN SAS', nit: '900123456' }])
    }
    if (ruta === '/empresas/1/dian/habilitacion' && metodo === 'GET') {
      return responder(route, {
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
      })
    }
    if (ruta === '/facturacion/1/validar' && metodo === 'POST') {
      return responder(route, [])
    }
    if (ruta === '/facturacion/1/emitir' && metodo === 'POST') {
      return responder(route, {
        exitoso: true,
        id: 88,
        numeroCompleto: 'FV 0002',
        cufe: 'cufe-e2e-0002',
        estado: 'EMITIDO',
        qrUrl: null,
        mensaje: 'Aceptado',
        errores: [],
      })
    }

    return responder(route, { mensaje: 'Ruta no implementada en el mock E2E' }, 404)
  })
}

test('venta del ERP se convierte en factura y asiento', async ({ page }) => {
  test.setTimeout(30000)
  await preparar(page)
  await page.goto('/app/facturacion/nueva')

  await expect(page.getByRole('heading', { name: 'Nueva factura electrónica' })).toBeVisible()
  await expect(page.getByText('Habilitación en producción activa: emisión permitida.')).toBeVisible()

  await page.getByLabel('Número de documento').fill('800123456')
  await page.getByLabel('Nombre / razón social').fill('Cliente ERP')
  await page.getByLabel('Descripción').fill('Venta desde pedido')
  await page.getByLabel('Valor unitario').fill('1250000')

  await page.getByRole('button', { name: 'Emitir factura' }).click()
  await expect(page.getByText('Estado: EMITIDO', { timeout: 15000 })).toBeVisible({ timeout: 15000 })
  await expect(page.getByText('FV 0002', { timeout: 15000 })).toBeVisible({ timeout: 15000 })
})
