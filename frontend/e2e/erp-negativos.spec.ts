import { type Page } from '@playwright/test'
import { expect, test } from './fixtures'
import { token } from './helpers'

type Opciones = {
  empresaId?: number
  firmado?: boolean
  duplicado?: boolean
  estadoHabilitacion?: string
  fallarHabilitacion?: boolean
}

async function entrar(page: Page, empresaId = 1) {
  await page.addInitScript(({ valor }) => {
    localStorage.setItem('magnetixdian_token', valor)
    localStorage.setItem('magnetixdian_refresh', 'refresh-e2e')
  }, { valor: token(empresaId) })
}

function responder(route: import('@playwright/test').Route, cuerpo: unknown, estado = 200) {
  return route.fulfill({
    status: estado,
    contentType: 'application/json',
    body: JSON.stringify(cuerpo),
  })
}

const PLANES = [
  { id: 1, codigo: 'BASICO', nombre: 'Básico', descripcion: 'Plan de prueba', precioMensual: 99000, moneda: 'COP', limiteFacturasMes: 100, limiteUsuarios: 2, orden: 1 },
]

async function mockBase(page: Page, opciones: Opciones = {}) {
  const empresaId = opciones.empresaId ?? 1
  const peticiones: string[] = []

  await page.route('**/api/**', async (route) => {
    const ruta = new URL(route.request().url()).pathname.replace(/^\/api/, '')
    const metodo = route.request().method()
    peticiones.push(`${metodo} ${ruta}`)

    if (ruta === '/auth/me' && metodo === 'GET') {
      return responder(route, {
        id: 1,
        username: 'admin',
        nombre: 'Admin',
        email: 'admin@ejemplo.com',
        roles: ['ROLE_ADMIN'],
        empresaId,
        empresaNit: '900123456',
        empresaRazonSocial: 'MagnetixDIAN SAS',
      })
    }
    if (ruta === '/planes' && metodo === 'GET') {
      return responder(route, PLANES)
    }
    if (ruta === '/pagos/checkout' && metodo === 'POST') {
      return responder(route, {
        checkoutUrl: 'https://checkout.e2e.local/p/PAY-E2E-001',
        referencia: 'PAY-E2E-001',
        monto: 99000,
        moneda: 'COP',
        estado: 'PENDIENTE',
      })
    }
    if (/^\/pagos\/[^/]+\/webhook-estado$/.test(ruta) && metodo === 'GET') {
      return responder(route, {
        referencia: 'PAY-E2E-001',
        proveedor: 'WOMPI',
        estado: opciones.duplicado ? 'RECHAZADO' : 'APROBADO',
        firmado: opciones.firmado ?? true,
        eventId: opciones.duplicado ? 'evt-duplicado' : 'evt-unico',
        procesadoEn: opciones.duplicado ? null : new Date().toISOString(),
        comprobanteNumero: opciones.duplicado ? null : 'COMP-E2E-001',
        mensaje: opciones.duplicado ? 'Evento duplicado: no procesado' : 'Webhook verificado',
      })
    }
    if (ruta === `/empresas/${empresaId}/dian/habilitacion` && metodo === 'GET') {
      if (opciones.fallarHabilitacion) {
        return responder(route, { mensaje: 'Acceso denegado' }, 403)
      }
      return responder(route, {
        empresaId,
        modo: 'ADQUIRIDO_CLIENTE',
        estado: opciones.estadoHabilitacion ?? 'BORRADOR',
        resolucionNumero: null,
        resolucionFecha: null,
        prefijo: null,
        rangoDesde: null,
        rangoHasta: null,
        testSetId: null,
        softwareId: null,
        notificarAdquirente: false,
        certificadoNombre: null,
        switchoverEn: null,
        aprobadoEn: null,
        auditoria: [],
      })
    }
    if (ruta === '/empresas/1/branding' && metodo === 'GET') {
      return responder(route, { empresaId: 1, publicSlug: 'magnetixdian', displayName: 'MagnetixDIAN', logoUrl: null, primaryColor: '#1565c0', accentColor: '#ef6c00', fontFamily: 'Inter', invoiceFooter: null, whatsappNumber: null, whatsappTemplate: null, pwaThemeColor: '#1565c0', pwaBackgroundColor: '#ffffff' })
    }
    if (ruta === '/empresas/1/suscripcion' && metodo === 'GET') {
      return responder(route, { estado: 'ACTIVA', plan: { codigo: 'BASICO', nombre: 'Básico', precioMensual: 99000, moneda: 'COP', limiteFacturasMes: 50, limiteUsuarios: 1 }, proveedor: 'SIMULADO', referenciaExterna: 'PAY-E2E-001', periodoInicio: '2026-11-01', periodoFin: '2026-11-30', uso: { facturasMes: 0, facturasRestantes: 50, facturasExcedidas: false, usuarios: 1, usuariosRestantes: 1, usuariosExcedidos: false } })
    }
    if (ruta === '/empresas/1/integraciones' && metodo === 'GET') {
      return responder(route, [])
    }

    return route.continue()
  })

  return { peticiones }
}

async function pagar(page: Page) {
  await page.goto('/checkout?empresa=1&plan=BASICO')
  await page.getByLabel('Correo del pagador').fill('admin@ejemplo.com')
  await page.getByRole('button', { name: 'Continuar al pago' }).click()
  await expect(page.getByText('Referencia: PAY-E2E-001')).toBeVisible()
  await page.getByRole('button', { name: 'Consultar estado del webhook' }).click()
}

test.describe('Negativos ERP', () => {
  test('webhook sin firma se marca como inválido', async ({ page }) => {
    await entrar(page)
    await mockBase(page, { firmado: false })
    await pagar(page)
    await expect(page.getByText(/firma ausente o inválida/)).toBeVisible()
  })

  test('replay del evento de pago se rechaza', async ({ page }) => {
    await entrar(page)
    await mockBase(page, { duplicado: true })
    await pagar(page)
    await expect(page.getByText('Evento duplicado: no procesado')).toBeVisible()
    await expect(page.getByText(/firma válida/)).toBeVisible()
  })

  test('sin TEST_SET_APROBADO la emisión está bloqueada', async ({ page }) => {
    await entrar(page)
    await mockBase(page, { estadoHabilitacion: 'BORRADO' })
    await page.goto('/app/facturacion/nueva')
    await expect(page.getByText(/Emisión bloqueada/)).toBeVisible()
    await expect(page.getByRole('button', { name: 'Emitir factura' })).toBeDisabled()
  })

  test('la empresa activa nunca consulta datos de otra empresa', async ({ page }) => {
    await entrar(page, 2)
    const { peticiones } = await mockBase(page, { empresaId: 2, fallarHabilitacion: true })
    await page.goto('/app/habilitacion-dian')
    await expect(page.getByText('No se pudo consultar la habilitación DIAN de la empresa.')).toBeVisible()
    expect(peticiones.some((peticion) => peticion.includes('/empresas/1/'))).toBe(false)
    expect(peticiones.some((peticion) => peticion.includes('/empresas/2/dian/habilitacion'))).toBe(true)
  })
})