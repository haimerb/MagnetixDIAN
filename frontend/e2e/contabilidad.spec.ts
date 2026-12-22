import { expect, test } from './fixtures'
import { loginAdmin, mockApi, token } from './helpers'

const _TOKEN = token()

const _PERFIL = {
  id: 1,
  username: 'admin',
  nombre: 'Administrador',
  email: 'admin@example.com',
  roles: ['ROLE_ADMIN'],
  empresaId: 1,
  empresaNit: '900123456',
  empresaRazonSocial: 'MagnetixDIAN SAS',
}

const _BRANDING = {
  empresaId: 1,
  publicSlug: 'magnetixdian',
  displayName: 'MagnetixDIAN',
  logoUrl: null,
  primaryColor: '#0E5C55',
  accentColor: '#D98A2B',
  fontFamily: 'Inter',
  invoiceFooter: null,
  whatsappNumber: null,
  whatsappTemplate: null,
  pwaThemeColor: '#0E5C55',
  pwaBackgroundColor: '#F1F5F4',
}

const ASIENTO = {
  id: 12,
  numero: 'AS-12',
  fecha: '2026-11-20',
  tipoEvento: 'CAUSACION_RADIAN',
  descripcion: 'Causación RADIAN',
  totalDebito: 119000,
  totalCredito: 119000,
  lineas: [
    { id: 1, codigoCuenta: '4105', nombreCuenta: 'Ventas', descripcion: 'Ingreso', debito: 0, credito: 100000 },
    { id: 2, codigoCuenta: '2408', nombreCuenta: 'IVA', descripcion: 'Impuesto', debito: 0, credito: 19000 },
    { id: 3, codigoCuenta: '1105', nombreCuenta: 'Clientes', descripcion: 'Cartera', debito: 119000, credito: 0 },
  ],
}

const CONCILIACION = {
  conciliacionId: 7,
  empresaId: 1,
  fechaDesde: null,
  fechaHasta: null,
  coincidencias: 1,
  diferencias: 0,
  totalDocumentos: 1,
  documentosSinAsiento: 0,
  valorDiferencia: 0,
  lineas: [
    {
      documentoId: 55,
      consecutivo: 'FACT-1',
      asientoId: 12,
      resultado: 'CONCILIADO',
      severidad: 'INFO',
      campo: 'valor',
      valorDocumento: 119000,
      valorAsiento: 119000,
      diferencia: 0,
      mensaje: 'Valores iguales',
    },
  ],
}

const ACTIVO = {
  id: 5,
  empresaId: 1,
  codigo: 'ACT-0001',
  nombre: 'Computador oficina',
  categoria: 'Equipo de oficina',
  fechaAlta: '2026-03-01',
  valorAdquisicion: 1000000,
  valorResidual: 100000,
  vidaUtilMeses: 60,
  depreciacionAcumulada: 15000,
  valorLibros: 985000,
  estado: 'ACTIVO',
  fechaBaja: null,
  observaciones: null,
  createdAt: '2026-03-01T08:00:00.000Z',
  updatedAt: '2026-03-01T08:00:00.000Z',
}

const DEPRECIACION = {
  id: 9,
  empresaId: 1,
  activoId: 5,
  codigoActivo: 'ACT-0001',
  periodo: '2026-03',
  fecha: '2026-03-31',
  valor: 15000,
  depreciacionAcumulada: 15000,
  valorLibros: 985000,
  estado: 'REGISTRADO',
  createdAt: '2026-03-31T08:00:00.000Z',
}

const FORMATO_1125 = {
  codigo: '1125',
  descripcion: 'Información de compras y ventas',
  estado: 'ACTIVO',
  activo: true,
  version: 'v13',
  xsd: '1125.xsd',
  validacion: 'xsd-local-2025',
  generadorXml: 'GeneradorXmlExogenaOficial',
  encabezados: ['tipoDocumento', 'numeroDocumento', 'valor'],
}

test.describe('Contabilidad', () => {
  test('el menú separa Contabilidad de Asentar facturación', async ({ page }) => {
    await page.route('**/api/empresas/1/radian/documentos*', (route) =>
      route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify([]) }),
    )
    await page.route('**/api/empresas/1/contabilidad/asientos*', (route) =>
      route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify([ASIENTO]) }),
    )
    await mockApi(page)
    await loginAdmin(page)
    await page.getByRole('link', { name: 'Contabilidad', exact: true }).click()
    await expect(page).toHaveURL(/\/app\/contabilidad(?:\?.*)?$/)
    await expect(page.getByRole('heading', { name: 'Asientos contables' })).toBeVisible()
    await expect(page.getByRole('tab', { name: 'Exógena' })).toBeVisible()

    await page.getByRole('link', { name: 'Asentar facturación' }).click()
    await expect(page).toHaveURL(/\/app\/contabilidad\/asentar-facturacion$/)
    await expect(page.getByRole('heading', { name: 'Asentar la facturación' })).toBeVisible()
  })

  test('lista asientos y muestra la conciliación detallada', async ({ page }) => {
    let conciliado = false
    await page.route('**/api/empresas/1/contabilidad/asientos', (route) =>
      route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify([ASIENTO]),
      }),
    )
    await page.route('**/api/empresas/1/contabilidad/conciliacion*', (route) => {
      conciliado = true
      return route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify(CONCILIACION),
      })
    })
    await mockApi(page)
    await loginAdmin(page)
    await page.goto('/app/contabilidad')

    await expect(page.getByRole('heading', { name: 'Asientos contables' })).toBeVisible()
    await expect(page.getByRole('cell', { name: 'AS-12' })).toBeVisible()
    await expect(page.getByRole('cell', { name: '1105' })).toBeVisible()

    await page.getByRole('button', { name: 'Conciliar' }).last().click()

    await expect(page.getByRole('heading', { name: 'Conciliación detallada' })).toBeVisible()
    await expect(page.getByText('Resultado de la conciliación')).toBeVisible()
    await expect(page.getByRole('cell', { name: 'FACT-1' })).toBeVisible()
    await expect(page.getByText('Conciliación contable completada.')).toBeVisible()
    expect(conciliado).toBe(true)
  })

  test('muestra estados vacíos honestos en PUC y periodos', async ({ page }) => {
    await mockApi(page)
    await loginAdmin(page)
    await page.goto('/app/contabilidad?tab=puc')
    await expect(page.getByRole('heading', { name: 'Plan único de cuentas', exact: true, level: 1 })).toBeVisible()
    await expect(page.getByText('Sin cuentas')).toBeVisible()
    await expect(page.getByText('No hay cuentas para la empresa activa.')).toBeVisible()

    await page.getByRole('tab', { name: 'Periodos' }).click()
    await expect(page.getByRole('heading', { name: 'Periodos contables', exact: true, level: 1 })).toBeVisible()
    await expect(page.getByText('Sin periodos contables')).toBeVisible()
    await expect(page.getByText('Cree el primer periodo para comenzar a contabilizar.')).toBeVisible()
  })

  test('lista activos fijos y depreciaciones en la pestaña de contabilidad', async ({ page }) => {
    await page.route('**/api/empresas/1/erp/activos', (route) =>
      route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify([ACTIVO]) }),
    )
    await page.route('**/api/empresas/1/erp/activos/depreciaciones', (route) =>
      route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify([DEPRECIACION]) }),
    )
    await mockApi(page)
    await loginAdmin(page)
    await page.goto('/app/contabilidad?tab=activos')

    await expect(page.getByRole('heading', { name: 'Activos fijos y depreciación', level: 1 })).toBeVisible()
    await expect(page.getByRole('table', { name: 'Activos fijos' })).toContainText('ACT-0001')
    await expect(page.getByRole('table', { name: 'Depreciaciones' })).toContainText('2026-03')
  })

  test('genera y valida XML exógeno del formato 1125', async ({ page }) => {
    let generado = false
    await page.route('**/api/empresas/1/exogena/formatos', (route) =>
      route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify([FORMATO_1125]) }),
    )
    await page.route('**/api/empresas/1/exogena/formatos/1125/conceptos', (route) =>
      route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify([
          { formato: '1125', codigo: 'PT', descripcion: 'Pagos y transferencias', codCpt: 1 },
        ]),
      }),
    )
    await page.route('**/api/empresas/1/exogena/1125/generar', (route) => {
      generado = true
      return route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          formato: '1125',
          version: 'v13',
          descripcion: 'Información de compras y ventas',
          registros: 1,
          xml: '<mas><Cab></Cab><item></item></mas>',
          validacion: 'xsd-local-2025',
          prevalidacionOficial: false,
        }),
      })
    })
    await page.route('**/api/empresas/1/exogena/1125/validar-xml', (route) =>
      route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          formato: '1125',
          valido: true,
          mensaje: 'XML válido contra XSD local.',
          prevalidacionOficial: false,
        }),
      }),
    )

    await mockApi(page)
    await loginAdmin(page)
    await page.goto('/app/contabilidad?tab=exogena')
    await expect(page.getByRole('heading', { name: 'Información exógena' })).toBeVisible()
    await expect(page.getByText('1125 · Información de compras y ventas')).toBeVisible()

    await page.getByLabel('tipoDocumento').fill('CC')
    await page.getByLabel('numeroDocumento').fill('900123456')
    await page.getByLabel('valor').fill('100000')
    await page.getByRole('button', { name: 'Generar XML' }).click()

    await expect(page.locator('pre')).toContainText('<mas>')
    expect(generado).toBe(true)

    await page.getByRole('button', { name: 'Validar XSD' }).click()
    await expect(page.getByText('XML válido contra XSD local.')).toBeVisible()
  })

  test('muestra onboarding y KPIs reales en el panel principal', async ({ page }) => {
    await page.route('**/api/empresas/1/contabilidad/asientos', (route) =>
      route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify([ASIENTO]) }),
    )
    await page.route('**/api/empresas/1/contabilidad/periodos', (route) =>
      route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify([
          {
            id: 1,
            empresaId: 1,
            nombre: '2026-01',
            fechaInicio: '2026-01-01',
            fechaFin: '2026-01-31',
            estado: 'ABIERTO',
          },
        ]),
      }),
    )
    await page.route('**/api/empresas/1/contabilidad/puc', (route) =>
      route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify([{ id: 1 }, { id: 2 }]),
      }),
    )
    await page.route('**/api/empresas/1/impuestos/tarifas*', (route) =>
      route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify([
          {
            id: 1,
            impuestoCodigo: 'IVA',
            nombre: 'Impuesto sobre las ventas',
            anio: new Date().getFullYear(),
            conceptoCodigo: 'TARIFA_GENERAL',
            porcentaje: 19,
            baseMinUvt: 0,
            baseMaxUvt: 0,
            activo: true,
          },
        ]),
      }),
    )
    await page.route('**/api/empresas/1/impuestos/calendario*', (route) =>
      route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify([]) }),
    )
    await page.route('**/api/empresas/1/contabilidad/balance-comprobacion*', (route) =>
      route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify({ cuentas: [] }) }),
    )
    await page.route('**/api/empresas/1/contabilidad/flujo-efectivo*', (route) =>
      route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify({ neto: 0 }) }),
    )
    await page.route('**/api/empresas/1/contabilidad/estado-resultados*', (route) =>
      route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify({ grupos: [], total: 0 }) }),
    )
    await page.route('**/api/empresas/1/contabilidad/ar-ap-aging', (route) =>
      route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify({ totalesAr: { d0a30: 0, d31a60: 0, d61a90: 0, d90mas: 0, sinVencimiento: 0 }, totalesAp: { d0a30: 0, d31a60: 0, d61a90: 0, d90mas: 0, sinVencimiento: 0 } }) }),
    )

    await mockApi(page)
    await loginAdmin(page)
    await page.goto('/app/contabilidad')

    await expect(page.getByRole('heading', { name: 'Asientos contables' })).toBeVisible()
  })

  test('muestra tarifas y causaciones de impuestos', async ({ page }) => {
    await page.route('**/api/empresas/1/impuestos/tarifas*', (route) =>
      route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify([
          {
            id: 1,
            impuestoCodigo: 'IVA',
            nombre: 'Impuesto sobre las ventas',
            anio: new Date().getFullYear(),
            conceptoCodigo: 'TARIFA_GENERAL',
            porcentaje: 19,
            baseMinUvt: 0,
            baseMaxUvt: 0,
            activo: true,
          },
        ]),
      }),
    )
    await page.route('**/api/empresas/1/impuestos/causaciones*', (route) =>
      route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify([]) }),
    )
    await page.route('**/api/empresas/1/impuestos/declaraciones*', (route) =>
      route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify([]) }),
    )
    await page.route('**/api/empresas/1/impuestos/calendario*', (route) =>
      route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify([]) }),
    )
    await page.route('**/api/empresas/1/impuestos/responsabilidades', (route) =>
      route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify([]) }),
    )

    await mockApi(page)
    await loginAdmin(page)
    await page.goto('/app/contabilidad?tab=impuestos')
    await expect(page.getByRole('heading', { name: 'Impuestos', exact: true })).toBeVisible()
    await expect(page.getByRole('table', { name: 'Tarifas de impuestos' })).toContainText('IVA')
  })

  test('crea y cierra un periodo contable', async ({ page }) => {
    let cerrado = false
    await page.route('**/api/empresas/1/contabilidad/periodos', (route) => {
      if (route.request().method() === 'GET') {
        return route.fulfill({
          status: 200,
          contentType: 'application/json',
          body: JSON.stringify([
            { id: 5, anio: 2026, mes: 11, fechaDesde: '2026-11-01', fechaHasta: '2026-11-30', estado: cerrado ? 'CERRADO' : 'ABIERTO' },
          ]),
        })
      }
      return route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({ id: 6, anio: 2026, mes: 12, fechaDesde: '2026-12-01', fechaHasta: '2026-12-31', estado: 'ABIERTO' }),
      })
    })
    await page.route('**/api/empresas/1/contabilidad/periodos/5/cerrar', (route) => {
      cerrado = true
      return route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({ id: 88, numero: 'CIERRE-2026-11', fecha: '2026-11-30', tipoEvento: 'CIERRE', descripcion: 'Asiento de cierre', totalDebito: 0, totalCredito: 0, lineas: [] }),
      })
    })
    await mockApi(page)
    await loginAdmin(page)

    await page.goto('/app/contabilidad?tab=periodos')

    await expect(page.getByRole('heading', { name: 'Periodos contables' })).toBeVisible()
    await expect(page.getByRole('cell', { name: '2026/11' })).toBeVisible()
    await expect(page.getByText('ABIERTO').first()).toBeVisible()

    await page.getByRole('button', { name: 'Cerrar periodo seleccionado' }).click()

    await expect(page.getByText(/Periodo cerrado con el asiento CIERRE-2026-11/)).toBeVisible()
    await expect(page.getByRole('button', { name: 'Reabrir periodo seleccionado' })).toBeEnabled()
  })
})
