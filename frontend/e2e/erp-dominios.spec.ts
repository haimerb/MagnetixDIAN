import { type Page } from '@playwright/test'
import { expect, test } from './fixtures'
import { loginAdmin } from './helpers'
import { stubERPDominios } from './test-helpers'

async function abrirSubmenu(page: Page) {
  await page
    .getByRole('navigation', { name: 'Navegación lateral' })
    .getByRole('button', { name: 'ERP', exact: true })
    .click()
}

test.describe('ERP · dominios', () => {
  test.beforeEach(async ({ page }) => {
    await stubERPDominios(page)
    await loginAdmin(page)
  })

  test('el submenú ERP expone los seis dominios registrados', async ({ page }) => {
    await abrirSubmenu(page)

    for (const etiqueta of [
      'Ventas',
      'Compras',
      'Inventario',
      'Tesorería',
      'Exógena',
      'Integraciones',
    ]) {
      await expect(
        page.getByRole('list', { name: 'Submenú ERP' }).getByRole('link', { name: etiqueta, exact: true }),
      ).toBeVisible()
    }
  })

  test('Compras abre desde el menú y muestra el estado contable', async ({ page }) => {
    await page.route('**/api/empresas/1/erp/compras/ordenes', (route) =>
      route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify([{ id: 11, empresaId: 1, numero: 'OC-2026-001', proveedorId: '900123456', proveedorNombre: 'Proveedor Andino', estado: 'CONTABILIZADA', subtotal: 1000000, impuestos: 190000, total: 1190000, observaciones: null, fecha: '2026-11-20', createdAt: '2026-11-20T00:00:00Z', updatedAt: '2026-11-20T00:00:00Z' }]) }),
    )
    await page.route('**/api/empresas/1/erp/compras/recepciones', (route) =>
      route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify([]) }),
    )
    await page.route('**/api/empresas/1/erp/inventario/movimientos', (route) =>
      route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify([]) }),
    )
    await page.route('**/api/empresas/1/erp/inventario/existencias', (route) =>
      route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify([]) }),
    )
    await page.route('**/api/empresas/1/erp/inventario/traslados', (route) =>
      route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify([]) }),
    )
    await page.route('**/api/empresas/1/erp/tesoreria/movimientos', (route) =>
      route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify([]) }),
    )
    await page.route('**/api/empresas/1/erp/tesoreria/cuentas-bancarias', (route) =>
      route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify([]) }),
    )
    await page.route('**/api/empresas/1/erp/tesoreria/pagos-proveedor', (route) =>
      route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify([]) }),
    )
    await page.route('**/api/empresas/1/erp/tesoreria/cobros-cliente', (route) =>
      route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify([]) }),
    )

    await abrirSubmenu(page)
    await page
      .getByRole('list', { name: 'Submenú ERP' })
      .getByRole('link', { name: 'Compras', exact: true })
      .click()

    await expect(page).toHaveURL(/\/app\/erp\/compras$/)
    await expect(page.getByRole('list', { name: 'Submenú ERP' })).toHaveCount(0)
    expect(await page.evaluate(() => document.body.style.overflow)).not.toBe('hidden')
    await expect(page.getByRole('heading', { name: 'Compras', exact: true, level: 1 })).toBeVisible()
    await expect(page.getByRole('cell', { name: 'OC-2026-001' })).toBeVisible()
    await expect(page.getByRole('cell', { name: 'Proveedor Andino' })).toBeVisible()
    await expect(page.getByText('Contabilizada', { exact: true }).first()).toBeVisible()
  })

  test('Inventario abre desde el menú y muestra movimientos de bodega', async ({ page }) => {
    await page.route('**/api/empresas/1/erp/compras/ordenes', (route) =>
      route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify([]) }),
    )
    await page.route('**/api/empresas/1/erp/compras/recepciones', (route) =>
      route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify([]) }),
    )
    await page.route('**/api/empresas/1/erp/inventario/movimientos', (route) =>
      route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify([{ id: 21, empresaId: 1, tipo: 'ENTRADA', bodega: 'Bodega principal', productoId: 'PROD-1', descripcion: 'Laptop X1', cantidad: 12, costoUnitario: 1000000, costoPromedio: 1000000, existenciaAnterior: 18, existenciaNueva: 30, fecha: '2026-11-21', referenciaTipo: null, referenciaId: null, estado: 'ACTIVO', observaciones: null, createdAt: '2026-11-21T00:00:00Z' }]) }),
    )
    await page.route('**/api/empresas/1/erp/inventario/existencias', (route) =>
      route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify([{ empresaId: 1, bodega: 'Bodega principal', productoId: 'PROD-1', existencia: 30, costoPromedio: 1000000, updatedAt: '2026-11-21T00:00:00Z' }]) }),
    )
    await page.route('**/api/empresas/1/erp/inventario/traslados', (route) =>
      route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify([]) }),
    )
    await page.route('**/api/empresas/1/erp/tesoreria/movimientos', (route) =>
      route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify([]) }),
    )
    await page.route('**/api/empresas/1/erp/tesoreria/cuentas-bancarias', (route) =>
      route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify([]) }),
    )
    await page.route('**/api/empresas/1/erp/tesoreria/pagos-proveedor', (route) =>
      route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify([]) }),
    )
    await page.route('**/api/empresas/1/erp/tesoreria/cobros-cliente', (route) =>
      route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify([]) }),
    )

    await abrirSubmenu(page)
    await page
      .getByRole('list', { name: 'Submenú ERP' })
      .getByRole('link', { name: 'Inventario', exact: true })
      .click()

    await expect(page).toHaveURL(/\/app\/erp\/inventario$/)
    await expect(page.getByRole('list', { name: 'Submenú ERP' })).toHaveCount(0)
    expect(await page.evaluate(() => document.body.style.overflow)).not.toBe('hidden')
    await expect(page.getByRole('heading', { name: 'Inventario', exact: true, level: 1 })).toBeVisible()
    await expect(page.getByRole('cell', { name: 'Laptop X1' })).toBeVisible()
    await expect(page.getByRole('cell', { name: 'Bodega principal' }).first()).toBeVisible()
    await expect(page.getByRole('cell', { name: 'Entrada' })).toBeVisible()
  })

  test('Tesorería abre desde el menú y muestra ingresos y egresos', async ({ page }) => {
    await page.route('**/api/empresas/1/erp/compras/ordenes', (route) =>
      route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify([]) }),
    )
    await page.route('**/api/empresas/1/erp/compras/recepciones', (route) =>
      route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify([]) }),
    )
    await page.route('**/api/empresas/1/erp/inventario/movimientos', (route) =>
      route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify([]) }),
    )
    await page.route('**/api/empresas/1/erp/inventario/existencias', (route) =>
      route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify([]) }),
    )
    await page.route('**/api/empresas/1/erp/inventario/traslados', (route) =>
      route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify([]) }),
    )
    await page.route('**/api/empresas/1/erp/tesoreria/movimientos', (route) =>
      route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify([{ id: 31, empresaId: 1, cuentaBancariaId: 5, tipo: 'EGRESO', fecha: '2026-11-22', valor: 450000, saldoAnterior: 3200000, saldoNuevo: 2750000, referenciaTipo: 'PAGO', referenciaId: '3', estado: 'ACTIVO', descripcion: 'Pago proveedor', createdAt: '2026-11-22T00:00:00Z' }]) }),
    )
    await page.route('**/api/empresas/1/erp/tesoreria/cuentas-bancarias', (route) =>
      route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify([{ id: 5, empresaId: 1, banco: 'Banco de Pruebas', numeroCuenta: '123456789', tipoCuenta: 'CORRIENTE', moneda: 'COP', saldo: 2750000, activa: true, estado: 'ACTIVA', createdAt: '2026-11-01T00:00:00Z', updatedAt: '2026-11-22T00:00:00Z' }]) }),
    )
    await page.route('**/api/empresas/1/erp/tesoreria/pagos-proveedor', (route) =>
      route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify([]) }),
    )
    await page.route('**/api/empresas/1/erp/tesoreria/cobros-cliente', (route) =>
      route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify([]) }),
    )

    await abrirSubmenu(page)
    await page
      .getByRole('list', { name: 'Submenú ERP' })
      .getByRole('link', { name: 'Tesorería', exact: true })
      .click()

    await expect(page).toHaveURL(/\/app\/erp\/tesoreria$/)
    await expect(page.getByRole('list', { name: 'Submenú ERP' })).toHaveCount(0)
    expect(await page.evaluate(() => document.body.style.overflow)).not.toBe('hidden')
    await expect(page.getByRole('heading', { name: 'Tesorería', exact: true, level: 1 })).toBeVisible()
    await expect(page.getByRole('cell', { name: '#5' }).first()).toBeVisible()
    await expect(page.getByRole('cell', { name: 'Pago proveedor' })).toBeVisible()
    await expect(page.getByRole('cell', { name: 'EGRESO' })).toBeVisible()
  })

  test('el submenú ERP también funciona en el drawer móvil', async ({ page }) => {
    await page.setViewportSize({ width: 390, height: 844 })
    await page.getByRole('button', { name: 'Abrir menú de navegación' }).click()
    await page
      .getByRole('navigation', { name: 'Navegación lateral' })
      .getByRole('button', { name: 'ERP', exact: true })
      .click()
    await page
      .getByRole('list', { name: 'Submenú ERP' })
      .getByRole('link', { name: 'Tesorería', exact: true })
      .click()

    await expect(page).toHaveURL(/\/app\/erp\/tesoreria$/)
    await expect(page.getByRole('list', { name: 'Submenú ERP' })).toHaveCount(0)
    await expect(page.getByRole('heading', { name: 'Tesorería', exact: true, level: 1 })).toBeVisible()
  })

  test('Fase 2 · Compras crea una orden de compra', async ({ page }) => {
    await page.route('**/api/empresas/1/erp/compras/ordenes', (route) =>
      route.fulfill({ status: 201, contentType: 'application/json', body: JSON.stringify({ id: 12, empresaId: 1, compraId: 11, numero: 'OC-2026-002', fecha: '2026-11-22', bodega: 'Bodega principal', estado: 'CONTABILIZADA', total: 1000000, observaciones: null, createdAt: '2026-11-22T00:00:00Z', updatedAt: '2026-11-22T00:00:00Z', lineas: [] }) }),
    )
    await page.goto('/app/erp/compras')
    await page.getByLabel('Número', { exact: true }).fill('OC-2026-002')
    await page.getByRole('combobox', { name: 'Proveedor' }).fill('Proveedor Fase 2')
    await page.getByRole('option', { name: /Proveedor Fase 2/ }).click()
    await page.getByRole('button', { name: 'Crear orden' }).click()

    await expect(page.getByText('Orden de compra OC-2026-001 creada.')).toBeVisible()
  })

  test('Fase 2 · Inventario registra una entrada', async ({ page }) => {
    await page.route('**/api/empresas/1/erp/inventario/movimientos', (route) =>
      route.fulfill({ status: 201, contentType: 'application/json', body: JSON.stringify({ id: 22, empresaId: 1, tipo: 'ENTRADA', bodega: 'Bodega principal', productoId: 'PROD-2', descripcion: 'Producto 2', cantidad: 10, costoUnitario: 500000, costoPromedio: 500000, existenciaAnterior: 20, existenciaNueva: 30, fecha: '2026-11-22', referenciaTipo: null, referenciaId: null, estado: 'ACTIVO', observaciones: null, createdAt: '2026-11-22T00:00:00Z' }) }),
    )
    await page.goto('/app/erp/inventario')
    await page.getByRole('combobox', { name: 'Producto', exact: true }).fill('PROD-2')
    await page.getByRole('combobox', { name: 'Producto', exact: true }).press('Enter')
    await page.getByRole('button', { name: 'Registrar movimiento' }).click()

    await expect(page.getByText('Movimiento ENTRADA registrado. Saldo: 30.')).toBeVisible()
  })

  test('Fase 2 · Inventario traslada existencias entre bodegas', async ({ page }) => {
    await page.route('**/api/empresas/1/erp/inventario/traslados', (route) =>
      route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify({ salida: { id: 23, empresaId: 1, tipo: 'SALIDA', bodega: 'Principal', productoId: 'PROD-2', descripcion: 'Producto 2', cantidad: 5, costoUnitario: 500000, costoPromedio: 500000, existenciaAnterior: 30, existenciaNueva: 25, fecha: '2026-11-22', referenciaTipo: 'TRASLADO', referenciaId: null, estado: 'ACTIVO', observaciones: null, createdAt: '2026-11-22T00:00:00Z' }, entrada: { id: 24, empresaId: 1, tipo: 'ENTRADA', bodega: 'Bodega secundaria', productoId: 'PROD-2', descripcion: 'Producto 2', cantidad: 5, costoUnitario: 500000, costoPromedio: 500000, existenciaAnterior: 0, existenciaNueva: 5, fecha: '2026-11-22', referenciaTipo: 'TRASLADO', referenciaId: '23', estado: 'ACTIVO', observaciones: null, createdAt: '2026-11-22T00:00:00Z' } }) }),
    )
    await page.goto('/app/erp/inventario')
    await page.getByLabel('Bodega origen').fill('Principal')
    await page.getByLabel('Bodega destino').fill('Bodega secundaria')
    await page.getByRole('combobox', { name: 'Producto del traslado' }).fill('PROD-2')
    await page.getByRole('combobox', { name: 'Producto del traslado' }).press('Enter')
    await page.getByLabel('Cantidad a trasladar').fill('5')
    await page.getByRole('button', { name: 'Registrar traslado' }).click()

    await expect(page.getByText('Traslado registrado. Saldo en Bodega secundaria: 5.')).toBeVisible()
  })

  test('Fase 2 · Tesorería crea cuenta, paga y cobra', async ({ page }) => {
    await page.route('**/api/empresas/1/erp/tesoreria/cuentas-bancarias', (route) =>
      route.fulfill({ status: 201, contentType: 'application/json', body: JSON.stringify({ id: 6, empresaId: 1, banco: 'Banco Fase 2', numeroCuenta: '987654321', tipoCuenta: 'CORRIENTE', moneda: 'COP', saldo: 0, activa: true, estado: 'ACTIVA', createdAt: '2026-11-22T00:00:00Z', updatedAt: '2026-11-22T00:00:00Z' }) }),
    )
    await page.route('**/api/empresas/1/erp/tesoreria/pagos-proveedor', (route) =>
      route.fulfill({ status: 201, contentType: 'application/json', body: JSON.stringify({ id: 5, empresaId: 1, compraId: 11, cuentaBancariaId: 6, proveedorId: '900123456', proveedorNombre: 'Proveedor Fase 2', fecha: '2026-11-22', valor: 100000, medioPago: 'TRANSFERENCIA', referencia: 'TR-003', estado: 'ACTIVO', observaciones: null, createdAt: '2026-11-22T00:00:00Z' }) }),
    )
    await page.route('**/api/empresas/1/erp/tesoreria/cobros-cliente', (route) =>
      route.fulfill({ status: 201, contentType: 'application/json', body: JSON.stringify({ id: 6, empresaId: 1, pedidoId: 3, cuentaBancariaId: 6, clienteId: '800123456', clienteNombre: 'Cliente Fase 2', fecha: '2026-11-22', valor: 50000, medioPago: 'TRANSFERENCIA', referencia: 'TR-004', estado: 'ACTIVO', observaciones: null, createdAt: '2026-11-22T00:00:00Z' }) }),
    )
    await page.goto('/app/erp/tesoreria')
    await page.getByLabel('Banco', { exact: true }).fill('Banco Fase 2')
    await page.getByLabel('Número de cuenta', { exact: true }).fill('987654321')
    await page.getByRole('button', { name: 'Crear cuenta' }).click()
    await expect(page.getByText('Cuenta 123456789 creada.')).toBeVisible()

    await expect(page.getByRole('button', { name: 'Registrar pago' })).toBeEnabled()
    await page.getByRole('button', { name: 'Registrar pago' }).click()
    await expect(page.getByText(/Pago a proveedor registrado/)).toBeVisible()

    await expect(page.getByRole('button', { name: 'Registrar cobro' })).toBeEnabled()
    await page.getByRole('button', { name: 'Registrar cobro' }).click()
    await expect(page.getByText(/Cobro a cliente registrado/)).toBeVisible()
  })
})