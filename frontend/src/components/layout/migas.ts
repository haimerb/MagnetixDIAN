export type Miga = {
  label: string
  to: string
}

const ETIQUETAS: Record<string, string> = {
  app: 'Inicio',
  facturacion: 'Facturación',
  contabilidad: 'Contabilidad',
  'asentar-facturacion': 'Asentar facturación',
  erp: 'ERP',
  ventas: 'Ventas',
  compras: 'Compras',
  inventario: 'Inventario',
  tesoreria: 'Tesorería',
  nomina: 'Nómina',
  'documentos-soporte': 'Documentos soporte',
  exogena: 'Exógena',
  integraciones: 'Integraciones',
  empresa: 'Empresa',
  nueva: 'Nueva factura',
  config: 'Configuración',
  carga: 'Carga masiva',
  'importacion-avanzada': 'Importación avanzada',
  'importacion-universal': 'Importación universal',
  'migracion-contable': 'Migración contable',
  'factura-rapida': 'Factura rápida',
  'habilitacion-dian': 'Habilitación DIAN',
  validacion: 'Validación',
  reporte: 'Reporte',
  guia: 'Guía',
  suscripcion: 'Suscripción',
  cuenta: 'Cambiar contraseña',
}

function etiquetaSegmento(segmento: string, anterior: string | undefined) {
  if (/^\d+$/.test(segmento)) {
    const base =
      anterior === 'validacion' ? 'Validación' : anterior === 'reporte' ? 'Reporte' : 'Detalle'
    return `${base} #${segmento}`
  }
  return (
    ETIQUETAS[segmento] ??
    segmento
      .split('-')
      .map((parte) => parte.charAt(0).toUpperCase() + parte.slice(1))
      .join(' ')
  )
}

export function construirMigas(pathname: string): Miga[] {
  const segmentos = pathname.split('/').filter(Boolean)
  if (segmentos[0] !== 'app') return []

  let acumulado = ''
  return segmentos.map((segmento, indice) => {
    acumulado += `/${segmento}`
    return {
      label: etiquetaSegmento(segmento, segmentos[indice - 1]),
      to: acumulado,
    }
  })
}
