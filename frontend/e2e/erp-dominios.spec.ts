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
    await page.goto('/app/erp/compras')
    await page.getByLabel('Número', { exact: true }).fill('OC-2026-002')
    await page.getByRole('combobox', { name: 'Proveedor' }).fill('Proveedor Fase 2')
    await page.getByRole('option', { name: /Proveedor Fase 2/ }).click()
    await page.getByRole('button', { name: 'Crear orden' }).click()

    await expect(page.getByText('Orden de compra OC-2026-001 creada.')).toBeVisible()
  })

  test('Fase 2 · Inventario registra una entrada', async ({ page }) => {
    await page.goto('/app/erp/inventario')
    await page.getByRole('combobox', { name: 'Producto', exact: true }).fill('PROD-2')
    await page.getByRole('combobox', { name: 'Producto', exact: true }).press('Enter')
    await page.getByRole('button', { name: 'Registrar movimiento' }).click()

    await expect(page.getByText('Movimiento ENTRADA registrado. Saldo: 30.')).toBeVisible()
  })

  test('Fase 2 · Inventario traslada existencias entre bodegas', async ({ page }) => {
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