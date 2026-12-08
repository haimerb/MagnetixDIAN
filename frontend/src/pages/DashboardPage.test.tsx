import { ThemeProvider } from '@mui/material/styles'
import { render, screen } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import {
  listarAsientosContables,
  listarCuentasPuc,
  listarPeriodosContables,
  listarTarifasImpuesto,
  listarCalendarioTributario,
  obtenerArApAging,
  obtenerBalanceComprobacion,
  obtenerEstadoResultados,
  obtenerFlujoEfectivo,
} from '../api/client'
import { useEmpresaActiva } from '../features/auth/useEmpresaActiva'
import theme from '../theme/theme'
import DashboardPage from './DashboardPage'

vi.mock('../api/client', () => ({
  listarAsientosContables: vi.fn(),
  listarCuentasPuc: vi.fn(),
  listarPeriodosContables: vi.fn(),
  listarTarifasImpuesto: vi.fn(),
  listarCalendarioTributario: vi.fn(),
  obtenerArApAging: vi.fn(),
  obtenerBalanceComprobacion: vi.fn(),
  obtenerEstadoResultados: vi.fn(),
  obtenerFlujoEfectivo: vi.fn(),
}))

vi.mock('../features/auth/useEmpresaActiva', () => ({
  useEmpresaActiva: vi.fn(),
}))

vi.mock('../features/auth/usePermisos', () => ({
  usePermisos: () => ({ isAdmin: true, hasRole: (rol: string) => rol === 'ROLE_ADMIN', sesion: null }),
}))

const periodoAbierto = {
  id: 1,
  empresaId: 1,
  anio: 2026,
  mes: 1,
  fechaDesde: '2026-01-01',
  fechaHasta: '2026-01-31',
  estado: 'ABIERTO',
}

const periodoCerrado = {
  ...periodoAbierto,
  id: 2,
  estado: 'CERRADO',
}

function renderDashboard() {
  return render(
    <ThemeProvider theme={theme}>
      <MemoryRouter>
        <DashboardPage />
      </MemoryRouter>
    </ThemeProvider>,
  )
}

describe('DashboardPage', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    vi.mocked(useEmpresaActiva).mockReturnValue({ empresaId: 1, cargando: false })
    vi.mocked(listarAsientosContables).mockResolvedValue([{ id: 1 } as never])
    vi.mocked(listarPeriodosContables).mockResolvedValue([
      periodoAbierto as never,
      periodoCerrado as never,
    ])
    vi.mocked(listarCuentasPuc).mockResolvedValue([{ id: 1 }, { id: 2 }, { id: 3 }] as never)
    vi.mocked(listarTarifasImpuesto).mockResolvedValue([{ id: 1 }, { id: 2 }] as never)
    vi.mocked(listarCalendarioTributario).mockResolvedValue([])
    vi.mocked(obtenerArApAging).mockResolvedValue({
      ar: [],
      ap: [],
      totalesAr: { d0a30: 0, d31a60: 0, d61a90: 0, d90mas: 0, sinVencimiento: 0, total: 0 },
      totalesAp: { d0a30: 0, d31a60: 0, d61a90: 0, d90mas: 0, sinVencimiento: 0, total: 0 },
    })
    vi.mocked(obtenerBalanceComprobacion).mockResolvedValue(null as never)
    vi.mocked(obtenerEstadoResultados).mockResolvedValue(null as never)
    vi.mocked(obtenerFlujoEfectivo).mockResolvedValue(null as never)
  })

  it('muestra KPIs reales y el progreso de onboarding', async () => {
    renderDashboard()

    expect(await screen.findByText('4 de 4 completados')).toBeTruthy()
    expect(screen.getByText('Asientos contables')).toBeTruthy()
    expect(screen.getByText('Plan de Cuentas')).toBeTruthy()
    expect(screen.getByText('Tarifas de impuestos')).toBeTruthy()
    expect(screen.getByText('1 cerrado')).toBeTruthy()
    expect(screen.getByText('Onboarding completo. La empresa está lista para operar su contabilidad.')).toBeTruthy()
    expect(listarTarifasImpuesto).toHaveBeenCalledWith(1, 2026)
  })

  it('navega a cada paso del onboarding', async () => {
    renderDashboard()
    await screen.findByText('4 de 4 completados')

    const enlaces = screen.getAllByRole('link').map((enlace) => enlace.getAttribute('href'))
    expect(enlaces).toEqual(
      expect.arrayContaining([
        '/app/contabilidad?tab=puc',
        '/app/contabilidad?tab=periodos',
        '/app/contabilidad?tab=asientos',
        '/app/contabilidad?tab=impuestos',
      ]),
    )
  })

  it('muestra pendientes cuando faltan datos', async () => {
    vi.mocked(listarAsientosContables).mockResolvedValue([] as never)
    vi.mocked(listarTarifasImpuesto).mockResolvedValue([] as never)
    renderDashboard()

    expect(await screen.findByText('2 de 4 completados')).toBeTruthy()
    expect(screen.getByText('Registrar asiento')).toBeTruthy()
    expect(screen.getByText('Configurar impuestos')).toBeTruthy()
  })

  it('tolera respuestas vacías sin romper las gráficas', async () => {
    vi.mocked(obtenerArApAging).mockResolvedValue([] as never)
    vi.mocked(obtenerEstadoResultados).mockResolvedValue([] as never)
    renderDashboard()

    expect(await screen.findByText('Panel Principal')).toBeTruthy()
    expect(screen.queryByRole('img', { name: 'Cartera por cobrar y por pagar por rango de vencimiento' })).toBeNull()
  })

  it('muestra el error cuando falla la carga de indicadores', async () => {
    vi.mocked(listarCuentasPuc).mockRejectedValue(new Error('fallo'))
    renderDashboard()

    expect(
      await screen.findByText('No se pudieron cargar los indicadores contables.'),
    ).toBeTruthy()
  })

  it('muestra estado de carga mientras consulta los indicadores', () => {
    vi.mocked(listarAsientosContables).mockReturnValue(new Promise(() => {}))
    vi.mocked(listarPeriodosContables).mockReturnValue(new Promise(() => {}))
    vi.mocked(listarCuentasPuc).mockReturnValue(new Promise(() => {}))
    vi.mocked(listarTarifasImpuesto).mockReturnValue(new Promise(() => {}))
    renderDashboard()

    expect(screen.getByText('Cargando primeros pasos…')).toBeTruthy()
  })

  it('muestra un aviso cuando no hay empresa activa', async () => {
    vi.mocked(useEmpresaActiva).mockReturnValue({ empresaId: null, cargando: false })
    renderDashboard()

    expect(
      screen.getByText(
        'No tiene una empresa asignada. Contacte al administrador para vincular su cuenta a una empresa.',
      ),
    ).toBeTruthy()
    expect(screen.queryByText('Primeros pasos')).toBeNull()
  })
})
