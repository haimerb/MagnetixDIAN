import { describe, expect, it } from 'vitest'
import {
  etiquetaCuenta,
  etiquetaTercero,
  normalizarProductos,
  numeroNoNegativo,
  numeroPositivo,
  valorTercero,
} from './maestros'

describe('maestros ERP', () => {
  it('arma etiquetas legibles para terceros y cuentas', () => {
    expect(etiquetaTercero({ nombre: 'ACME', nit: '9001' })).toBe('ACME · 9001')
    expect(valorTercero({ codigo: 'T-1', id: 9 })).toBe('T-1')
    expect(etiquetaCuenta({ id: 1, codigo: '1105', nombre: 'Caja', tipo: 'ACTIVO', naturaleza: 'DEBITO', activa: true })).toBe('1105 Caja')
  })

  it('normaliza productos únicos y ordenados', () => {
    expect(
      normalizarProductos([
        { id: 'P-2', descripcion: 'Mouse' },
        { id: 'P-1', descripcion: 'Teclado' },
        { id: 'P-2', descripcion: 'Duplicado' },
        { id: '  ', descripcion: 'Vacío' },
      ]),
    ).toEqual([
      { id: 'P-1', descripcion: 'Teclado' },
      { id: 'P-2', descripcion: 'Mouse' },
    ])
  })

  it('valida números de formulario', () => {
    expect(numeroPositivo('10')).toBe(10)
    expect(numeroPositivo('0')).toBeNull()
    expect(numeroNoNegativo('0')).toBe(0)
    expect(numeroNoNegativo('-1')).toBeNull()
  })
})
