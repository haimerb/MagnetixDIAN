import { ThemeProvider } from '@mui/material/styles'
import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import {
  exportarReporteContable,
  obtenerBalanceComprobacion,
  obtenerBalanceGeneralComparativo,
  obtenerBalanceGeneralNiif,
  obtenerEstadoResultadosComparativo,
  obtenerEstadoResultadosNiif,
} from '../../api/client'
import theme from '../../theme/theme'
import BalancesTab from './BalancesTab'

vi.mock('../../api/client', () => ({
  exportarReporteContable: vi.fn(),
  obtenerBalanceComprobacion: vi.fn(),
  obtenerBalanceGeneral: vi.fn(),
  obtenerBalanceGeneralComparativo: vi.fn(),
  obtenerBalanceGeneralNiif: vi.fn(),
  obtenerEstadoResultados: vi.fn(),
  obtenerEstadoResultadosNiif: vi.fn(),
  obtenerEstadoResultadosComparativo: vi.fn(),
  obtenerFlujoEfectivo: vi.fn(),
}))

vi.mock('../../utils/descargarArchivo', () => ({
  descargarBlob: vi.fn(),
}))

const cuenta = {
  codigo: '110505',
  nombre: 'Caja',
  tipo: 'ACTIVO',
  naturaleza: 'DEUDORA',
  saldoInicial: 0,
  debito: 100,
  credito: 0,
  saldoFinal: 100,
}

const comprobacion = {
  cuentas: [cuenta],
  totalSaldoInicial: 0,
  totalDebito: 100,
  totalCredito: 0,
  totalSaldoFinal: 100,
}

const niif = {
  titulo: 'Balance general NIIF',
  fechaCorte: '2026-01-31',
  totalActivo: 1490,
  totalPasivo: 190,
  totalPatrimonio: 500,
  totalPasivoPatrimonio: 1490,
  resultadoEjercicio: 800,
  ecuacionCuadra: true,
  totalActivoCorriente: 900,
  totalActivoNoCorriente: 590,
  totalPasivoCorriente: 190,
  totalPasivoNoCorriente: 0,
  grupos: [{ nombre: 'Activo corriente', cuentas: [cuenta], total: 1490 }],
}

const resultadosNiif = {
  titulo: 'Estado de resultados NIIF',
  fechaDesde: '2026-01-01',
  fechaHasta: '2026-01-31',
  totalIngresos: 1000,
  totalIngresosOperacionales: 1000,
  totalCostoVentas: 400,
  utilidadBruta: 600,
  totalGastosOperacionales: 100,
  utilidadOperacional: 500,
  totalGastosNoOperacionales: 50,
  resultadoEjercicio: 450,
  grupos: [
    { nombre: 'Ingresos operacionales', cuentas: [cuenta], total: 1000 },
    { nombre: 'Costo de ventas', cuentas: [], total: 400 },
  ],
}

const comparativo = {
  titulo: 'Balance general comparativo',
  desdeActual: '2026-01-01',
  hastaActual: '2026-01-31',
  desdeComparativo: '2025-01-01',
  hastaComparativo: '2025-01-31',
  grupos: [
    {
      nombre: 'Activo corriente',
      cuentas: [{ codigo: '110505', nombre: 'Caja', saldoActual: 100, saldoComparativo: 80 }],
      totalActual: 1490,
      totalComparativo: 1200,
    },
  ],
  totalActual: 1490,
  totalComparativo: 1200,
}

function renderTab() {
  return render(
    <ThemeProvider theme={theme}>
      <BalancesTab empresaId={1} cargandoEmpresa={false} />
    </ThemeProvider>,
  )
}

async function elegirReporte(nombre: string) {
  await userEvent.click(screen.getByLabelText('Reporte'))
  await userEvent.click(await screen.findByRole('option', { name: nombre }))
}

describe('BalancesTab', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    vi.mocked(obtenerBalanceComprobacion).mockResolvedValue(comprobacion)
    vi.mocked(obtenerBalanceGeneralNiif).mockResolvedValue(niif)
    vi.mocked(obtenerBalanceGeneralComparativo).mockResolvedValue(comparativo)
    vi.mocked(obtenerEstadoResultadosNiif).mockResolvedValue(resultadosNiif)
    vi.mocked(obtenerEstadoResultadosComparativo).mockResolvedValue(comparativo)
    vi.mocked(exportarReporteContable).mockResolvedValue(new Blob(['ok']))
  })

  it('consulta el balance de comprobación por defecto', async () => {
    renderTab()

    expect(await screen.findByText('Caja')).toBeTruthy()
    expect(obtenerBalanceComprobacion).toHaveBeenCalledWith(1, expect.any(String), expect.any(String))
  })

  it('muestra los totales NIIF y la ecuación contable', async () => {
    renderTab()
    await screen.findByText('Caja')

    await elegirReporte('Balance general NIIF')

    expect(await screen.findByText('Ecuación cuadra')).toBeTruthy()
    expect(screen.getByText('Resultado del ejercicio')).toBeTruthy()
    expect(screen.getByText(/1\.490/)).toBeTruthy()
    expect(obtenerBalanceGeneralNiif).toHaveBeenCalledWith(1, expect.any(String))
  })

  it('muestra utilidad bruta y operacional del estado de resultados NIIF', async () => {
    renderTab()
    await screen.findByText('Caja')

    await elegirReporte('Estado de resultados NIIF')

    expect(await screen.findByText('Utilidad bruta')).toBeTruthy()
    expect(screen.getByText('Utilidad operacional')).toBeTruthy()
    expect(screen.getAllByText('Ingresos operacionales').length).toBeGreaterThan(0)
    expect(obtenerEstadoResultadosNiif).toHaveBeenCalledWith(1, expect.any(String), expect.any(String))
  })

  it('muestra columnas actual y anterior en comparativos', async () => {
    renderTab()
    await screen.findByText('Caja')

    await elegirReporte('Balance general comparativo')

    expect(await screen.findByText('Actual')).toBeTruthy()
    expect(screen.getByText('Anterior')).toBeTruthy()
    expect(screen.getAllByText('Variación').length).toBeGreaterThan(0)
    expect(screen.getByText(/2025-01-01/)).toBeTruthy()
    expect(obtenerBalanceGeneralComparativo).toHaveBeenCalledWith(1, expect.any(String))
  })

  it('exporta usando el reporte comparativo seleccionado', async () => {
    renderTab()
    await screen.findByText('Caja')

    await elegirReporte('Estado de resultados comparativo')
    await waitFor(() => expect(obtenerEstadoResultadosComparativo).toHaveBeenCalled())

    await userEvent.click(screen.getByRole('button', { name: 'Excel' }))

    await waitFor(() => {
      expect(exportarReporteContable).toHaveBeenCalledWith(
        1,
        'estado-resultados-comparativo',
        'xlsx',
        expect.objectContaining({ fechaDesde: expect.any(String), fechaHasta: expect.any(String) }),
      )
    })
  })
})
