import { type Page } from '@playwright/test'
import { token } from './helpers'

const TOKEN = token()

const PERFIL = {
  id: 1,
  username: 'admin',
  nombre: 'Administrador',
  email: 'admin@ejemplo.com',
  roles: ['ROLE_ADMIN'],
  empresaId: 1,
  empresaNit: '900123456',
  empresaRazonSocial: 'MagnetixDIAN SAS',
}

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

const PLANES = [
  { id: 1, codigo: 'BASICO', nombre: 'Básico', descripcion: 'Plan inicial', precioMensual: 99000, moneda: 'COP', limiteFacturasMes: 50, limiteUsuarios: 1, orden: 1 },
  { id: 2, codigo: 'PRO', nombre: 'Profesional', descripcion: 'Plan profesional', precioMensual: 199000, moneda: 'COP', limiteFacturasMes: 500, limiteUsuarios: 5, orden: 2 },
]

const SUSCRIPCION = {
  id: 1,
  empresaId: 1,
  plan: PLANES[0],
  estado: 'ACTIVA',
  proveedor: 'SIMULADO',
  referenciaExterna: 'PAY-E2E-001',
  periodoInicio: '2026-11-01',
  periodoFin: '2026-11-30',
  uso: { facturasMes: 0, facturasRestantes: 50, facturasExcedidas: false, usuarios: 1, usuariosRestantes: 1, usuariosExcedidos: false },
}

const PROVEEDORES = [
  'SIIGO', 'ALEGRA', 'ODOO', 'WORLD_OFFICE', 'HELISA',
  'SHOPIFY', 'WOOCOMMERCE', 'SAP_BUSINESS_ONE', 'DYNAMICS_365', 'NETSUITE',
]

const INTEGRACIONES_RESPONSE = PROVEEDORES.map((proveedor, indice) => ({
  id: indice + 1,
  proveedor,
  slug: proveedor.toLowerCase().replace(/_/g, '-'),
  activo: false,
  estado: 'DESCONFIGURADO',
  configurada: false,
  capacidades: ['SYNC_CLIENTES', 'SYNC_PRODUCTOS', 'EMITIR_FACTURA', 'CONSULTAR_ESTADO'],
  ultimoError: null,
  ultimaSincronizacion: null,
  webhookToken: null,
}))

export async function stubAuth(page: Page) {
  await page.route('**/api/auth/login', (route) => {
    const cuerpo = route.request().postDataJSON() as { password?: string }
    if (cuerpo.password === 'clave-incorrecta') {
      return route.fulfill({ status: 401, contentType: 'application/json', body: JSON.stringify({ message: 'Credenciales inválidas' }) })
    }
    return route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify({ accessToken: TOKEN, refreshToken: 'refresh-e2e', username: 'admin', roles: ['ROLE_ADMIN'] }) })
  })
  await page.route('**/api/auth/me', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify(PERFIL) }))
  await page.route('**/api/auth/refresh', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify({ accessToken: TOKEN, refreshToken: 'refresh-e2e' }) }))
  await page.route('**/api/auth/logout', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify({}) }))
  await page.route('**/api/auth/registro', (route) => {
    const cuerpo = route.request().postDataJSON() as { username?: string }
    return route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify({ empresaId: 1, usuarioId: 1, username: cuerpo.username ?? 'cliente', mensaje: 'Cuenta creada correctamente' }) })
  })
  await page.route('**/api/auth/forgot-password', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify({ mensaje: 'Si el usuario existe, enviaremos un enlace de recuperación.', enlace: null }) }))
  await page.route('**/api/auth/empresas', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify([{ id: 1, razonSocial: 'MagnetixDIAN SAS', nit: '900123456' }]) }))
}

export async function stubBranding(page: Page) {
  await stubAuth(page)
  await page.route('**/api/empresas/1/branding', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify(BRANDING) }))
}

export async function stubPlanes(page: Page) {
  await stubAuth(page)
  await page.route('**/api/planes', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify(PLANES) }))
}

export async function stubSuscripcion(page: Page) {
  await stubPlanes(page)
  await page.route('**/api/empresas/1/suscripcion', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify(SUSCRIPCION) }))
  await page.route('**/api/empresas/1/pagos/checkout', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify({ id: 1, referencia: 'PAY-E2E-001', proveedor: 'SIMULADO', planCodigo: 'BASICO', monto: 99000, moneda: 'COP', estado: 'APROBADO', url: null }) }))
}

export async function stubIntegraciones(page: Page) {
  await stubAuth(page)
  await page.route('**/api/empresas/1/integraciones', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify(INTEGRACIONES_RESPONSE) }))
}

export async function stubAdmin(page: Page) {
  await stubAuth(page)
  await page.route('**/api/admin/transmision', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify({ contenido: [], pagina: 0, tamano: 20, total: 0, totalPaginas: 0, primera: true, ultima: true }) }))
  await page.route('**/api/admin/empresas', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify([{ id: 1, razonSocial: 'MagnetixDIAN SAS', nit: '900123456' }]) }))
}

export async function stubContabilidad(page: Page) {
  await stubAuth(page)
  await page.route('**/api/empresas/1/contabilidad/asientos*', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify([]) }))
  await page.route('**/api/empresas/1/contabilidad/periodos', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify([]) }))
  await page.route('**/api/empresas/1/contabilidad/puc', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify([]) }))
  await page.route('**/api/empresas/1/contabilidad/conciliacion*', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify([]) }))
  await page.route('**/api/empresas/1/contabilidad/regimenes', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify([]) }))
  await page.route('**/api/empresas/1/contabilidad/centros-costo', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify([]) }))
  await page.route('**/api/empresas/1/contabilidad/terceros', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify([]) }))
  await page.route('**/api/empresas/1/contabilidad/resumen-cuentas*', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify([]) }))
  await page.route('**/api/empresas/1/contabilidad/resumen-terceros*', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify([]) }))
  await page.route('**/api/empresas/1/impuestos/tarifas*', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify([]) }))
  await page.route('**/api/empresas/1/impuestos/causaciones*', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify([]) }))
  await page.route('**/api/empresas/1/impuestos/declaraciones*', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify([]) }))
  await page.route('**/api/empresas/1/impuestos/calendario*', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify([]) }))
  await page.route('**/api/empresas/1/impuestos/responsabilidades', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify([]) }))
  await page.route('**/api/empresas/1/erp/activos', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify([]) }))
  await page.route('**/api/empresas/1/erp/activos/depreciaciones', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify([]) }))
  await page.route('**/api/empresas/1/exogena/formatos', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify([]) }))
  await page.route('**/api/empresas/1/exogena/formatos/1125/conceptos', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify([]) }))
  await page.route('**/api/empresas/1/exogena/1125/generar', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify({}) }))
  await page.route('**/api/empresas/1/exogena/1125/validar-xml', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify({}) }))
  await page.route('**/api/empresas/1/radian/documentos*', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify([]) }))
  await page.route('**/api/empresas/1/dian/habilitacion', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify({ estado: 'PRODUCCION' }) }))
  await page.route('**/api/empresas/1/dian/test-set*', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify({ estado: 'TEST_SET_APROBADO' }) }))
}

export async function stubERPDominios(page: Page) {
  await stubAuth(page)
  await page.route('**/api/admin/empresas', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify([{ id: 1, razonSocial: 'Magnetix SAS', nit: '900123456' }]) }))
  await page.route('**/api/empresas/1/contabilidad/terceros', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify([{ id: 1, codigo: '900123456', nombre: 'Proveedor Fase 2', nit: '900123456', activo: true }]) }))
  const empty = { contenido: [], pagina: 0, tamano: 20, total: 0, totalPaginas: 0, primera: true, ultima: true }
  await page.route('**/api/empresas/1/erp/compras/ordenes', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify(empty) }))
  await page.route('**/api/empresas/1/erp/compras/recepciones', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify(empty) }))
  await page.route('**/api/empresas/1/erp/inventario/movimientos', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify(empty) }))
  await page.route('**/api/empresas/1/erp/inventario/existencias', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify(empty) }))
  await page.route('**/api/empresas/1/erp/inventario/traslados', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify(empty) }))
  await page.route('**/api/empresas/1/erp/tesoreria/movimientos', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify(empty) }))
  await page.route('**/api/empresas/1/erp/tesoreria/cuentas-bancarias', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify(empty) }))
  await page.route('**/api/empresas/1/erp/tesoreria/pagos-proveedor', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify(empty) }))
  await page.route('**/api/empresas/1/erp/tesoreria/cobros-cliente', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify(empty) }))
}

export async function stubFlujoCompleto(page: Page) {
  await stubAuth(page)
  await page.route('**/api/planes', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify(PLANES) }))
  await page.route('**/api/pagos/checkout', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify({ checkoutUrl: 'https://checkout.e2e.local/p/PAY-E2E-001', referencia: 'PAY-E2E-001', monto: 99000, moneda: 'COP', estado: 'PENDIENTE' }) }))
  await page.route('**/api/pagos/**/webhook-estado', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify({ referencia: 'PAY-E2E-001', proveedor: 'WOMPI', estado: 'APROBADO', firmado: true, eventId: 'evt-pago-002', procesadoEn: new Date().toISOString(), comprobanteNumero: 'COMP-E2E-001', mensaje: 'Webhook verificado' }) }))
  await page.route('**/api/registro/verificar', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify({ empresaId: 1, estadoTenant: 'ACTIVO', emailVerificado: true, mensaje: 'Correo verificado correctamente.' }) }))
  await page.route('**/api/registro/reenviar', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify({ enviado: true, mensaje: 'Envíe el enlace desde su correo para completar la verificación.', token: null }) }))
  await page.route('**/api/empresas/1/dian/habilitacion', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify({ estado: 'BORRADOR' }) }))
  await page.route('**/api/empresas/1/dian/test-set/documentos', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify({ testSetId: 'TS-E2E-001', estado: 'TEST_SET_APROBADO', total: 10, aprobados: 10, rechazados: 0, documentos: [] }) }))
  await page.route('**/api/empresas/1/dian/switchover', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify({ estado: 'PRODUCCION' }) }))
  await page.route('**/api/facturacion/1/validar', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify([]) }))
  await page.route('**/api/facturacion/1/emitir', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify({ exitoso: true, id: 77, numeroCompleto: 'FV 0001', cufe: 'cufe-e2e-0001', estado: 'EMITIDO', qrUrl: null, mensaje: 'Aceptado', errores: [] }) }))
  await page.route('**/api/empresas/1/contabilidad/asientos/origen', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify({}) }))
  await page.route('**/api/empresas/1/exogena/formatos', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify([]) }))
  await page.route('**/api/empresas/1/exogena/generar', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify({ resultados: [] }) }))
}

export async function stubNegativos(page: Page, options: { estadoHabilitacion?: string; fallarHabilitacion?: boolean; empresaId?: number; firmado?: boolean; duplicado?: boolean } = {}) {
  const empresaId = options.empresaId ?? 1
  await page.route('**/api/auth/login', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify({ accessToken: token(empresaId), refreshToken: 'refresh-e2e', username: 'admin', roles: ['ROLE_ADMIN'] }) }))
  await page.route('**/api/auth/me', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify({ ...PERFIL, empresaId }) }))
  await page.route('**/api/planes', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify(PLANES) }))
  await page.route('**/api/pagos/checkout', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify({ checkoutUrl: 'https://checkout.e2e.local/p/PAY-E2E-001', referencia: 'PAY-E2E-001', monto: 99000, moneda: 'COP', estado: 'PENDIENTE' }) }))
  await page.route('**/api/pagos/**/webhook-estado', (route) => route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify({ referencia: 'PAY-E2E-001', proveedor: 'WOMPI', estado: options.duplicado ? 'RECHAZADO' : 'APROBADO', firmado: options.firmado ?? true, eventId: options.duplicado ? 'evt-duplicado' : 'evt-unico', procesadoEn: options.duplicado ? null : new Date().toISOString(), comprobanteNumero: options.duplicado ? null : 'COMP-E2E-001', mensaje: options.duplicado ? 'Evento duplicado: no procesado' : 'Webhook verificado' }) }))
  await page.route(`**/api/empresas/${empresaId}/dian/habilitacion`, (route) => {
    if (options.fallarHabilitacion) return route.fulfill({ status: 403, contentType: 'application/json', body: JSON.stringify({ mensaje: 'Acceso denegado' }) })
    return route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify({ estado: options.estadoHabilitacion ?? 'BORRADOR' }) })
  })
}