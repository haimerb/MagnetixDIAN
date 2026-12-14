import { type Page } from '@playwright/test'
import { expect, test } from './fixtures'
import { token } from './helpers'
import { stubNegativos } from './test-helpers'

test.describe('Negativos ERP', () => {
  test('webhook sin firma se marca como inválido', async ({ page }) => {
    await stubNegativos(page, { firmado: false })
    await page.goto('/checkout?empresa=1&plan=BASICO')
    await page.getByLabel('Correo del pagador').fill('admin@ejemplo.com')
    await page.getByRole('button', { name: 'Continuar al pago' }).click()
    await expect(page.getByText('Referencia: PAY-E2E-001')).toBeVisible()
    await page.getByRole('button', { name: 'Consultar estado del webhook' }).click()
    await expect(page.getByText(/firma ausente o inválida/)).toBeVisible()
  })

  test('replay del evento de pago se rechaza', async ({ page }) => {
    await stubNegativos(page, { duplicado: true })
    await page.goto('/checkout?empresa=1&plan=BASICO')
    await page.getByLabel('Correo del pagador').fill('admin@ejemplo.com')
    await page.getByRole('button', { name: 'Continuar al pago' }).click()
    await expect(page.getByText('Referencia: PAY-E2E-001')).toBeVisible()
    await page.getByRole('button', { name: 'Consultar estado del webhook' }).click()
    await expect(page.getByText('Evento duplicado: no procesado')).toBeVisible()
    await expect(page.getByText(/firma válida/)).toBeVisible()
  })

  test('sin TEST_SET_APROBADO la emisión está bloqueada', async ({ page }) => {
    await stubNegativos(page, { estadoHabilitacion: 'BORRADOR' })
    await page.addInitScript(({ valor }) => {
      localStorage.setItem('magnetixdian_token', valor)
      localStorage.setItem('magnetixdian_refresh', 'refresh-e2e')
    }, { valor: token() })
    await page.goto('/app/facturacion/nueva')
    await expect(page.getByText(/Emisión bloqueada/)).toBeVisible()
    await expect(page.getByRole('button', { name: 'Emitir factura' })).toBeDisabled()
  })

  test('la empresa activa nunca consulta datos de otra empresa', async ({ page }) => {
    await stubNegativos(page, { empresaId: 2, fallarHabilitacion: true })
    await page.addInitScript(({ valor }) => {
      localStorage.setItem('magnetixdian_token', valor)
      localStorage.setItem('magnetixdian_refresh', 'refresh-e2e')
    }, { valor: token(2) })
    await page.goto('/app/habilitacion-dian')
    await expect(page.getByText('No se pudo consultar la habilitación DIAN de la empresa.')).toBeVisible()
  })
})