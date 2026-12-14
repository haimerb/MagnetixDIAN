import { expect, type Page, type Route } from '@playwright/test'

const PROVEEDORES = [
  'SIIGO',
  'ALEGRA',
  'ODOO',
  'WORLD_OFFICE',
  'HELISA',
  'SHOPIFY',
  'WOOCOMMERCE',
  'SAP_BUSINESS_ONE',
  'DYNAMICS_365',
  'NETSUITE',
] as const

const PLANES = [
  {
    id: 1,
    codigo: 'BASICO',
    nombre: 'Básico',
    descripcion: 'Plan inicial',
    precioMensual: 99000,
    moneda: 'COP',
    limiteFacturasMes: 50,
    limiteUsuarios: 1,
    orden: 1,
  },
  {
    id: 2,
    codigo: 'PRO',
    nombre: 'Profesional',
    descripcion: 'Plan profesional',
    precioMensual: 199000,
    moneda: 'COP',
    limiteFacturasMes: 500,
    limiteUsuarios: 5,
    orden: 2,
  },
] as const

export function token(): string {
  const cabecera = Buffer.from(JSON.stringify({ alg: 'none', typ: 'JWT' })).toString('base64')
  const carga = Buffer.from(
    JSON.stringify({ sub: 'admin', roles: ['ROLE_ADMIN'], empresaId: 1 }),
  ).toString('base64')
  return `${cabecera}.${carga}.firma-e2e`
}

function responder(route: Route, cuerpo: unknown, estado = 200) {
  return route.fulfill({
    status: estado,
    contentType: 'application/json',
    body: JSON.stringify(cuerpo),
  })
}

function perfil() {
  return {
    id: 1,
    username: 'admin',
    nombre: 'Administrador',
    email: 'admin@ejemplo.com',
    roles: ['ROLE_ADMIN'],
    empresaId: 1,
    empresaNit: '900123456',
    empresaRazonSocial: 'MagnetixDIAN SAS',
  }
}

function paginaVacia() {
  return {
    contenido: [],
    pagina: 0,
    tamano: 20,
    total: 0,
    totalPaginas: 0,
    primera: true,
    ultima: true,
  }
}

function branding() {
  return {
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
}

function suscripcion(planCodigo: string) {
  const plan = PLANES.find((item) => item.codigo === planCodigo) ?? PLANES[0]
  return {
    id: 1,
    empresaId: 1,
    plan,
    estado: 'ACTIVA',
    proveedor: 'SIMULADO',
    referenciaExterna: 'PAY-E2E-001',
    periodoInicio: '2026-11-01',
    periodoFin: '2026-11-30',
    uso: {
      facturasMes: 0,
      facturasRestantes: plan.limiteFacturasMes,
      facturasExcedidas: false,
      usuarios: 1,
      usuariosRestantes: plan.limiteUsuarios,
      usuariosExcedidos: false,
    },
  }
}

export async function mockApi(page: Page) {
  let planCodigo = 'BASICO'

  await page.route('**/api/**', async (route) => {
    const url = new URL(route.request().url())
    const ruta = url.pathname.replace(/^\/api/, '')
    const metodo = route.request().method()

    // ===== AUTH =====
    if (ruta === '/auth/login' && metodo === 'POST') {
      const cuerpo = (route.request().postDataJSON() as { password?: string }) ?? {}
      if (cuerpo.password === 'clave-incorrecta') {
        return responder(route, { message: 'Credenciales inválidas' }, 401)
      }
      return responder(route, {
        accessToken: token(),
        refreshToken: 'refresh-e2e',
        username: 'admin',
        roles: ['ROLE_ADMIN'],
      })
    }
    if (ruta === '/auth/me' && metodo === 'GET') return responder(route, perfil())
    if (ruta === '/auth/refresh' && metodo === 'POST') {
      return responder(route, { accessToken: token(), refreshToken: 'refresh-e2e' })
    }
    if (ruta === '/auth/logout' && metodo === 'POST') return responder(route, {})
    if (ruta === '/auth/registro' && metodo === 'POST') {
      const cuerpo = route.request().postDataJSON() as { username?: string }
      return responder(route, {
        empresaId: 1,
        usuarioId: 1,
        username: cuerpo.username ?? 'cliente',
        mensaje: 'Cuenta creada correctamente',
      })
    }
    if (ruta === '/auth/forgot-password' && metodo === 'POST') {
      return responder(route, {
        mensaje: 'Si el usuario existe, enviaremos un enlace de recuperación.',
        enlace: null,
      })
    }
    if (ruta === '/auth/empresas' && metodo === 'GET') {
      return responder(route, [{ id: 1, razonSocial: 'MagnetixDIAN SAS', nit: '900123456' }])
    }

    // ===== SUSCRIPCIÓN / PAGOS =====
    if (ruta === '/planes' && metodo === 'GET') return responder(route, PLANES)
    if (ruta === '/empresas/1/suscripcion' && metodo === 'GET') {
      return responder(route, suscripcion(planCodigo))
    }
    if (ruta === '/empresas/1/pagos/checkout' && metodo === 'POST') {
      const cuerpo = route.request().postDataJSON() as { planCodigo?: string }
      planCodigo = cuerpo.planCodigo ?? 'BASICO'
      return responder(route, {
        id: 1,
        referencia: 'PAY-E2E-001',
        proveedor: 'SIMULADO',
        planCodigo,
        monto: 99000,
        moneda: 'COP',
        estado: 'APROBADO',
        url: null,
      })
    }
    if (ruta === '/empresas/1/pagos' && metodo === 'GET') return responder(route, [])
    if (ruta === '/empresas/1/api-keys' && metodo === 'GET') return responder(route, [])

    // ===== INTEGRACIONES =====
    if (ruta === '/empresas/1/integraciones' && metodo === 'GET') {
      return responder(
        route,
        PROVEEDORES.map((proveedor, indice) => ({
          id: indice + 1,
          proveedor,
          slug: proveedor.toLowerCase().replace(/_/g, '-'),
          activo: false,
          estado: 'DESCONFIGURADO',
          configurada: false,
          capacidades: [
            'SYNC_CLIENTES',
            'SYNC_PRODUCTOS',
            'EMITIR_FACTURA',
            'CONSULTAR_ESTADO',
          ],
          ultimoError: null,
          ultimaSincronizacion: null,
          webhookToken: null,
        })),
      )
    }
    if (ruta === '/empresas/1/integraciones/eventos' && metodo === 'GET') return responder(route, [])

    // ===== BRANDING =====
    if (ruta === '/empresas/1/branding' && metodo === 'GET') return responder(route, branding())

    // ===== ADMIN =====
    if (ruta === '/admin/transmision' && metodo === 'GET') return responder(route, paginaVacia())
    if (ruta === '/admin/usuarios/paginado' && metodo === 'GET') return responder(route, paginaVacia())
    if (ruta === '/admin/empresas' && metodo === 'GET') {
      return responder(route, [{ id: 1, razonSocial: 'MagnetixDIAN SAS', nit: '900123456' }])
    }
    if (ruta === '/admin/empresas/paginado' && metodo === 'GET') return responder(route, paginaVacia())
    if (ruta === '/admin/auditoria' && metodo === 'GET') return responder(route, paginaVacia())
    if (ruta.startsWith('/admin/calendario') && metodo === 'GET') return responder(route, [])

    // ===== CONTABILIDAD =====
    if (ruta === '/empresas/1/contabilidad/asientos' && metodo === 'GET')
      return responder(route, [])
    if (ruta === '/empresas/1/contabilidad/periodos' && metodo === 'GET')
      return responder(route, [])
    if (ruta === '/empresas/1/contabilidad/puc' && metodo === 'GET')
      return responder(route, [])
    if (ruta === '/empresas/1/contabilidad/conciliacion*' && metodo === 'GET')
      return responder(route, [])
    if (ruta === '/empresas/1/contabilidad/regimenes' && metodo === 'GET')
      return responder(route, [])
    if (ruta === '/empresas/1/contabilidad/centros-costo' && metodo === 'GET')
      return responder(route, [])
    if (ruta === '/empresas/1/contabilidad/terceros' && metodo === 'GET')
      return responder(route, [])
    if (ruta === '/empresas/1/contabilidad/resumen-cuentas*' && metodo === 'GET')
      return responder(route, [])
    if (ruta === '/empresas/1/contabilidad/resumen-terceros*' && metodo === 'GET')
      return responder(route, [])

    // ===== FACTURACIÓN =====
    if (ruta.startsWith('/facturacion/') && metodo === 'GET')
      return responder(route, [])
    if (ruta.startsWith('/facturacion/') && metodo === 'POST')
      return responder(route, { exitoso: true, id: 1, numeroCompleto: 'FV 0001' })
    if (ruta.startsWith('/facturacion/') && metodo === 'PUT') return responder(route, { exitoso: true })
    if (ruta.startsWith('/facturacion/') && metodo === 'DELETE') return responder(route, { exitoso: true })

    // ===== RADIAN / DOCUMENTOS =====
    if (ruta.startsWith('/empresas/1/radian/documentos') && metodo === 'GET')
      return responder(route, [])
    if (ruta.startsWith('/empresas/1/radian/documentos') && metodo === 'POST')
      return responder(route, { exitoso: true, id: 1 })
    if (ruta.startsWith('/empresas/1/radian/documentos/') && metodo === 'POST')
      return responder(route, { exitoso: true })

    // ===== DIAN HABILITACIÓN =====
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
    if (ruta === '/empresas/1/dian/habilitacion' && metodo === 'PUT') {
      return responder(route, {
        empresaId: 1,
        modo: 'ADQUIRIDO_CLIENTE',
        estado: 'PRODUCCION',
        auditoria: [],
      })
    }
    if (ruta.startsWith('/empresas/1/dian/test-set') && metodo === 'POST') {
      return responder(route, {
        testSetId: 'TS-E2E-001',
        estado: 'TEST_SET_APROBADO',
        total: 10,
        aprobados: 10,
        rechazados: 0,
        documentos: [],
      })
    }
    if (ruta.startsWith('/empresas/1/dian/test-set/') && metodo === 'GET') {
      return responder(route, {
        testSetId: 'TS-E2E-001',
        estado: 'TEST_SET_APROBADO',
        total: 10,
        aprobados: 10,
        rechazados: 0,
        documentos: [],
      })
    }
    if (ruta === '/empresas/1/dian/switchover' && metodo === 'POST') {
      return responder(route, {
        empresaId: 1,
        modo: 'ADQUIRIDO_CLIENTE',
        estado: 'PRODUCCION',
        switchoverEn: new Date().toISOString(),
        aprobadoEn: new Date().toISOString(),
        auditoria: [],
      })
    }

    // ===== EXÓGENA =====
    if (ruta === '/empresas/1/exogena/formatos' && metodo === 'GET')
      return responder(route, [])
    if (ruta.startsWith('/empresas/1/exogena/formatos/') && metodo === 'GET')
      return responder(route, [])
    if (ruta.startsWith('/empresas/1/exogena/') && metodo === 'POST')
      return responder(route, {
        anioGravable: new Date().getFullYear(),
        totalFormatos: 1,
        resultados: [
          {
            formato: '1001',
            descripcion: 'Principal',
            registros: 1,
            xml: '<Reporte/>',
            excel: null,
            validacion: 'VALIDADO',
            errores: [],
            prevalidacionOficial: false,
          },
        ],
        prevalidacionOficial: false,
      })
    if (ruta.startsWith('/empresas/1/exogena/') && metodo === 'POST') {
      return responder(route, { exitoso: true })
    }

    // ===== CONTABILIDAD / ASIENTOS / etc =====
    if (ruta.startsWith('/empresas/1/contabilidad/') && metodo === 'GET')
      return responder(route, [])
    if (ruta.startsWith('/empresas/1/contabilidad/') && metodo === 'POST')
      return responder(route, { exitoso: true })

    // ===== IMPUESTOS =====
    if (ruta.startsWith('/empresas/1/impuestos/') && metodo === 'GET') return responder(route, [])

    // ===== FALLBACK: cualquier ruta no manejada -> respuesta vacía =====
    await responder(route, metodo === 'GET' ? [] : {}, 200)
  })
}

export async function loginAdmin(page: Page) {
  const ip = `198.51.100.${Math.floor(Math.random() * 254) + 1}`
  await page.setExtraHTTPHeaders({ 'X-Forwarded-For': ip })
  await mockApi(page)
  await page.goto('/login')
  await page.getByLabel('Usuario').fill('admin')
  await page.getByLabel('Contraseña').fill('admin123')
  await page.getByRole('button', { name: 'Ingresar' }).click()
  await page.waitForURL(/\/app(?:\/.*)?$/)
  await expect(page.getByRole('heading', { name: 'Panel Principal' })).toBeVisible()
}
