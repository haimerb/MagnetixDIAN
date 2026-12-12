import { describe, expect, it } from 'vitest'
import { construirMigas } from './migas'

describe('construirMigas', () => {
  it('construye las migas de una ruta anidada', () => {
    expect(construirMigas('/app/contabilidad/asentar-facturacion')).toEqual([
      { label: 'Inicio', to: '/app' },
      { label: 'Contabilidad', to: '/app/contabilidad' },
      {
        label: 'Asentar facturación',
        to: '/app/contabilidad/asentar-facturacion',
      },
    ])
  })

  it('etiqueta los identificadores dinámicos según su sección', () => {
    const factura = construirMigas('/app/facturacion/42')
    expect(factura[factura.length - 1]).toEqual({
      label: 'Detalle #42',
      to: '/app/facturacion/42',
    })
    const reporte = construirMigas('/app/reporte/7')
    expect(reporte[reporte.length - 1]?.label).toBe('Reporte #7')
  })

  it('devuelve una sola miga para el panel principal', () => {
    expect(construirMigas('/app')).toEqual([{ label: 'Inicio', to: '/app' }])
  })

  it('ignora rutas fuera de la aplicación', () => {
    expect(construirMigas('/login')).toEqual([])
  })
})
