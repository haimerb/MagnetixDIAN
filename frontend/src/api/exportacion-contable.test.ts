import { afterEach, describe, expect, it, vi } from 'vitest'
import { descargarBlob } from '../utils/descargarArchivo'
import { api, exportarReporteContable } from './client'

afterEach(() => {
  vi.restoreAllMocks()
})

describe('exportarReporteContable', () => {
  it('llama al endpoint de exportación con formato, filtros y respuesta blob', async () => {
    const blob = new Blob(['contenido'], { type: 'application/pdf' })
    const get = vi.spyOn(api, 'get').mockResolvedValue({ data: blob } as never)

    const resultado = await exportarReporteContable(1, 'libro-diario', 'pdf', {
      fechaDesde: '2026-01-01',
      fechaHasta: '2026-01-31',
      codigoCuenta: '110505',
    })

    expect(resultado).toBe(blob)
    expect(get).toHaveBeenCalledWith(
      '/empresas/1/contabilidad/reportes/libro-diario/export',
      {
        params: {
          formato: 'pdf',
          fechaDesde: '2026-01-01',
          fechaHasta: '2026-01-31',
          codigoCuenta: '110505',
        },
        responseType: 'blob',
      },
    )
  })

  it('envía solo el formato cuando no se pasan filtros', async () => {
    const blob = new Blob(['contenido'], { type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' })
    const get = vi.spyOn(api, 'get').mockResolvedValue({ data: blob } as never)

    await exportarReporteContable(2, 'balance-general', 'xlsx')

    expect(get).toHaveBeenCalledWith(
      '/empresas/2/contabilidad/reportes/balance-general/export',
      { params: { formato: 'xlsx' }, responseType: 'blob' },
    )
  })
})

describe('descargarBlob', () => {
  it('crea un enlace temporal, dispara la descarga y revoca la URL', () => {
    const blob = new Blob(['contenido'])
    const createObjectURL = vi.fn(() => 'blob:test')
    const revokeObjectURL = vi.fn()
    Object.defineProperty(URL, 'createObjectURL', { configurable: true, value: createObjectURL })
    Object.defineProperty(URL, 'revokeObjectURL', { configurable: true, value: revokeObjectURL })
    const capturado: { enlace?: HTMLAnchorElement } = {}
    const click = vi.spyOn(HTMLAnchorElement.prototype, 'click').mockImplementation(function (
      this: HTMLAnchorElement,
    ) {
      capturado.enlace = this
    })

    descargarBlob(blob, 'libro-diario-2026-01-31.pdf')

    expect(createObjectURL).toHaveBeenCalledWith(blob)
    expect(click).toHaveBeenCalledTimes(1)
    expect(capturado.enlace?.download).toBe('libro-diario-2026-01-31.pdf')
    expect(revokeObjectURL).toHaveBeenCalledWith('blob:test')
  })
})
