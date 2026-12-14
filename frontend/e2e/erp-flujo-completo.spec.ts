import { type Page } from '@playwright/test'
import { expect, test } from './fixtures'
import { token } from './helpers'
import { stubFlujoCompleto } from './test-helpers'

test.describe('Flujo ERP completo', () => {
  test('landing → checkout → DIAN → factura → asiento → exógena 1001', async ({ page }) => {
    await stubFlujoCompleto(page)

    await page.addInitScript(({ valor }) => {
      localStorage.setItem('magnetixdian_token', valor)
      localStorage.setItem('magnetixdian_refresh', 'refresh-e2e')
    }, { valor: token() })

    await page.goto('/')
    await expect(page.getByRole('link', { name: 'Empezar gratis' }).first()).toBeVisible()

    await page.goto('/checkout?empresa=1&plan=BASICO&email=admin%40ejemplo.com')
    await expect(page.getByRole('heading', { name: 'Finalizar suscripción' })).toBeVisible()
    await page.getByRole('button', { name: 'Continuar al pago' }).click()
    await expect(page.getByText('Referencia: PAY-E2E-001')).toBeVisible()
    await page.getByRole('button', { name: 'Consultar estado del webhook' }).click()
    await expect(page.getByText(/firma válida/)).toBeVisible()

    await page.getByRole('link', { name: 'Verificar correo' }).click()
    await expect(page.getByRole('heading', { name: 'Verificación de correo' })).toBeVisible()
    await page.getByRole('button', { name: 'Reenviar verificación' }).click()
    await expect(page.getByText('Envíe el enlace desde su correo para completar la verificación.')).toBeVisible()

    await page.goto('/verificar-email?token=tok-e2e&email=admin%40ejemplo.com')
    await expect(page.getByText('Correo verificado correctamente.')).toBeVisible()
    await page.getByRole('link', { name: 'Continuar a habilitación DIAN' }).click()

    await expect(page.getByRole('heading', { name: 'Habilitación DIAN' })).toBeVisible()
    await expect(page.getByText(/bloqueada hasta completar el switchover/)).toBeVisible()
    await page.getByRole('button', { name: 'Guardar y continuar' }).click()

    await page.getByLabel('Número de resolución').fill('RES-2026-001')
    await page.getByLabel('Test Set ID').fill('TS-E2E-001')
    await page.getByRole('button', { name: 'Guardar y continuar' }).click()

    await expect(page.getByText(/El TEST SET tiene 10 documentos/)).toBeVisible()
    await page.getByRole('button', { name: 'Enviar TEST SET' }).click()
    await page.getByRole('button', { name: 'Consultar estado del TEST SET' }).click()

    await expect(page.getByText('Paso 4 · Switchover a producción')).toBeVisible()
    await page.getByLabel('Escriba APRUEBO_SWITCHOVER para confirmar').fill('APRUEBO_SWITCHOVER')
    await page.getByRole('button', { name: 'Confirmar switchover a producción' }).click()
    await expect(page.getByText(/Habilitación aprobada/)).toBeVisible()

    await page.getByRole('link', { name: 'Ir a facturación' }).click()
    await expect(page.getByRole('heading', { name: 'Nueva factura electrónica' })).toBeVisible()
    await page.getByLabel('Número de documento').fill('900123456')
    await page.getByLabel('Nombre / razón social').fill('Cliente E2E')
    await page.getByLabel('Descripción').fill('Servicio profesional')
    await page.getByLabel('Valor unitario').fill('1000000')
    await page.getByRole('button', { name: 'Validar' }).click()
    await expect(page.getByText('Documento válido.')).toBeVisible()
    await page.getByRole('button', { name: 'Emitir factura' }).click()
    await expect(page.getByText('Estado: EMITIDO')).toBeVisible()

    await expect(page.getByText(/Asiento AS-77 generado automáticamente/)).toBeVisible()
    await page.getByRole('link', { name: 'Generar exógena 1001' }).click()

    await expect(page.getByRole('heading', { name: 'Información exógena' })).toBeVisible()
    await expect(page.getByText('Prevalidación oficial DIAN: no disponible en este módulo.')).toBeVisible()
    await page.getByRole('button', { name: 'Generar Todo' }).click()
    await expect(page.getByRole('heading', { name: /Principal/ })).toBeVisible()
    await expect(page.getByText(/1 formato\(s\) generado\(s\)/)).toBeVisible()
  })
})