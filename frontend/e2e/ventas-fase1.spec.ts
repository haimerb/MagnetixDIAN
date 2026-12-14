import { type Page, type Route } from '@playwright/test'
import { expect, test } from './fixtures'
import { token } from './helpers'
import { stubAuth } from './test-helpers'

type PedidoMock = {
  id: number
  empresaId: number
  ordenVentaId: number
  consecutivo: string
  clienteId: string | null
  cliente: string
  estado: string
  subtotal: number
  impuestos: number
  total: number
  fecha: string
  facturaDianId: string | null
  observaciones: string | null
}

test('venta ERP genera pedido, factura DIAN y deja trazabilidad', async ({ page }) => {
  const pedidos: PedidoMock[] = []

  await stubAuth(page)
  await page.route('**/api/empresas/1/branding', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify({ empresaId: 1, publicSlug: 'magnetixdian', displayName: 'MagnetixDIAN', logoUrl: null, primaryColor: '#1565c0', accentColor: '#ef6c00', fontFamily: 'Inter', invoiceFooter: null, whatsappNumber: null, whatsappTemplate: null, pwaThemeColor: '#1565c0', pwaBackgroundColor: '#ffffff' }) }))
  await page.route('**/api/empresas/1/suscripcion', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify({ estado: 'ACTIVA', plan: { codigo: 'BASICO', nombre: 'Básico', precioMensual: 99000, moneda: 'COP', limiteFacturasMes: 50, limiteUsuarios: 1 }, proveedor: 'SIMULADO', referenciaExterna: 'PAY-E2E-001', periodoInicio: '2026-11-01', periodoFin: '2026-11-30', uso: { facturasMes: 0, facturasRestantes: 50, facturasExcedidas: false, usuarios: 1, usuariosRestantes: 1, usuariosExcedidos: false } }) }))
  await page.route('**/api/empresas/1/integraciones', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify([]) }))
  await page.route('**/api/empresas/1/contabilidad/terceros', (route) =>
    route.fulfill({
      status: 200,
      contentType: 'application/json',
      body: JSON.stringify([{ id: 1, codigo: '800123456', nombre: 'Cliente ERP', nit: '800123456', activo: true }]),
    }),
  )
  await page.route('**/api/empresas/1/erp/ventas/ordenes', (route) => {
    const cuerpo = route.request().postDataJSON() as Record<string, unknown>
    return route.fulfill({
      status: 200,
      contentType: 'application/json',
      body: JSON.stringify({
        id: 7,
        empresaId: 1,
        numero: cuerpo.numero,
        clienteId: cuerpo.clienteId,
        clienteNombre: cuerpo.clienteNombre,
        fecha: cuerpo.fecha,
        estado: 'BORRADOR',
        subtotal: cuerpo.subtotal,
        impuestos: cuerpo.impuestos,
        total: cuerpo.total,
        moneda: cuerpo.moneda,
        observaciones: cuerpo.observaciones,
        createdAt: new Date().toISOString(),
        updatedAt: new Date().toISOString(),
      }),
    })
  })
  await page.route('**/api/empresas/1/erp/ventas/pedidos', (route) => {
    if (route.request().method() === 'GET') {
      return route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify(pedidos) })
    }
    const cuerpo = route.request().postDataJSON() as Record<string, unknown>
    pedidos.push({
      id: 12,
      empresaId: 1,
      ordenVentaId: Number(cuerpo.ordenVentaId),
      consecutivo: String(cuerpo.numero),
      clienteId: cuerpo.clienteId as string | null,
      cliente: String(cuerpo.clienteNombre),
      estado: 'BORRADOR',
      subtotal: Number(cuerpo.subtotal),
      impuestos: Number(cuerpo.impuestos),
      total: Number(cuerpo.total),
      fecha: String(cuerpo.fecha),
      facturaDianId: null,
      observaciones: null,
    })
    return route.fulfill({ status: 201, contentType: 'application/json', body: JSON.stringify(pedidos[0]) })
  })
  await page.route('**/api/empresas/1/erp/ventas/pedidos/*/aprobar', (route) => {
    if (route.request().method() !== 'POST') return route.continue()
    const id = Number(route.request().url().split('/').pop())
    const pedido = pedidos.find((p) => p.id === id)
    if (!pedido) return route.fulfill({ status: 404, contentType: 'application/json', body: JSON.stringify({ message: 'Pedido no encontrado' }) })
    pedido.estado = 'APROBADO'
    return route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify(pedido) })
  })
  await page.route('**/api/facturacion/1/emitir', (route) => {
    const cuerpo = route.request().postDataJSON() as { pedidoId?: number }
    expect(cuerpo.pedidoId).toBe(12)
    const pedido = pedidos.find((p) => p.id === cuerpo.pedidoId)
    if (pedido) pedido.facturaDianId = 'FV 0002'
    return route.fulfill({
      status: 200,
      contentType: 'application/json',
      body: JSON.stringify({
        exitoso: true,
        id: 88,
        numeroCompleto: 'FV 0002',
        cufe: 'cufe-e2e-fase1',
        estado: 'EMITIDO',
        qrUrl: null,
        mensaje: 'Aceptado',
        errores: [],
      }),
    })
  })

  await page.addInitScript(({ valor }) => {
    localStorage.setItem('magnetixdian_token', valor)
    localStorage.setItem('magnetixdian_refresh', 'refresh-e2e')
  }, { valor: token() })

  await page.goto('/app/erp/ventas')

  await expect(page.getByRole('heading', { name: 'Ventas' })).toBeVisible()
  await page.getByLabel('Número').fill('PED-2026-001')
  await page.getByRole('combobox', { name: 'Cliente' }).fill('Cliente ERP')
  await page.getByRole('option', { name: /Cliente ERP/ }).click()
  await page.getByRole('button', { name: 'Crear pedido' }).click()

  await expect(page.getByText('PED-2026-001', { exact: true })).toBeVisible()
  await expect(page.getByText('Borrador', { exact: true })).toBeVisible()

  await page.getByRole('button', { name: 'Aprobar pedido' }).click()
  await expect(page.getByText('Aprobado', { exact: true })).toBeVisible()

  await page.getByRole('button', { name: 'Emitir factura' }).click()
  await expect(page.getByText('FV 0002', { exact: true })).toBeVisible()
  await expect(page.getByText('Factura FV 0002 vinculada al pedido PED-2026-001.')).toBeVisible()
})