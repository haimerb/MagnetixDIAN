import type { CuentaPuc, TerceroContable } from '../../api/client'

export type ProductoOpcion = {
  id: string
  descripcion?: string | null
}

export function etiquetaTercero(tercero: TerceroContable) {
  const nombre = String(tercero.nombre ?? '').trim()
  const nit = String(tercero.nit ?? tercero.codigo ?? '').trim()
  if (nombre && nit) return `${nombre} · ${nit}`
  return nombre || nit || 'Tercero sin nombre'
}

export function valorTercero(tercero: TerceroContable) {
  return String(tercero.nit ?? tercero.codigo ?? tercero.id ?? '').trim()
}

export function etiquetaCuenta(cuenta: CuentaPuc) {
  return `${cuenta.codigo} ${cuenta.nombre}`.trim()
}

export function etiquetaProducto(producto: ProductoOpcion) {
  const id = producto.id.trim()
  const descripcion = producto.descripcion?.trim()
  return descripcion ? `${id} · ${descripcion}` : id
}

export function normalizarProductos(productos: ProductoOpcion[]) {
  const vistos = new Set<string>()
  const resultado: ProductoOpcion[] = []
  for (const producto of productos) {
    const id = producto.id.trim()
    if (!id || vistos.has(id)) continue
    vistos.add(id)
    resultado.push({ id, descripcion: producto.descripcion?.trim() || null })
  }
  return resultado.sort((a, b) => a.id.localeCompare(b.id))
}

export function numeroPositivo(valor: string) {
  const numero = Number(valor)
  return Number.isFinite(numero) && numero > 0 ? numero : null
}

export function numeroNoNegativo(valor: string) {
  const numero = Number(valor)
  return Number.isFinite(numero) && numero >= 0 ? numero : null
}
