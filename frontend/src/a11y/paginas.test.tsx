import { ThemeProvider } from '@mui/material/styles'
import { render, screen } from '@testing-library/react'
import type { ReactNode } from 'react'
import { MemoryRouter } from 'react-router-dom'
import { beforeEach, describe, it, vi } from 'vitest'
import {
  listarAsientosContables,
  listarCuentasPuc,
  listarPeriodosContables,
  listarPlanes,
  listarTarifasImpuesto,
} from '../api/client'
import { useAuth } from '../features/auth/useAuth'
import { useEmpresaActiva } from '../features/auth/useEmpresaActiva'
import LoginPage from '../pages/LoginPage'
import LandingPage from '../pages/LandingPage'
import DashboardPage from '../pages/DashboardPage'
import theme from '../theme/theme'
import { expectSinViolacionesAxe } from '../test/axe'

vi.mock('../api/client', () => ({
  listarPlanes: vi.fn(),
  listarAsientosContables: vi.fn(),
  listarCuentasPuc: vi.fn(),
  listarPeriodosContables: vi.fn(),
  listarTarifasImpuesto: vi.fn(),
}))

vi.mock('../features/auth/useAuth', () => ({
  useAuth: vi.fn(),
}))

vi.mock('../features/auth/useEmpresaActiva', () => ({
  useEmpresaActiva: vi.fn(),
}))

function renderConTema(pagina: ReactNode) {
  return render(
    <ThemeProvider theme={theme}>
      <MemoryRouter>{pagina}</MemoryRouter>
    </ThemeProvider>,
  )
}

const periodoAbierto = {
  id: 1,
  empresaId: 1,
  nombre: '2026-01',
  fechaInicio: '2026-01-01',
  fechaFin: '2026-01-31',
  estado: 'ABIERTO',
}

const periodoCerrado = {
  ...periodoAbierto,
  id: 2,
  nombre: '2025-12',
  estado: 'CERRADO',
}

describe('accesibilidad axe en páginas clave', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    vi.mocked(useAuth).mockReturnValue({ login: vi.fn() } as never)
    vi.mocked(useEmpresaActiva).mockReturnValue({ empresaId: 1, cargando: false })
    vi.mocked(listarPlanes).mockResolvedValue([])
    vi.mocked(listarAsientosContables).mockResolvedValue([{ id: 1 } as never])
    vi.mocked(listarPeriodosContables).mockResolvedValue([
      periodoAbierto as never,
      periodoCerrado as never,
    ])
    vi.mocked(listarCuentasPuc).mockResolvedValue([{ id: 1 }] as never)
    vi.mocked(listarTarifasImpuesto).mockResolvedValue([{ id: 1 }] as never)
  })

  it('LandingPage no presenta violaciones WCAG A/AA', async () => {
    const { container } = renderConTema(<LandingPage />)
    await screen.findByText('Planes simples')

    await expectSinViolacionesAxe(container)
  })

  it('LoginPage no presenta violaciones WCAG A/AA', async () => {
    const { container } = renderConTema(<LoginPage />)
    await screen.findByRole('heading', { name: 'Ingresar' })

    await expectSinViolacionesAxe(container)
  })

  it('DashboardPage no presenta violaciones WCAG A/AA', async () => {
    const { container } = renderConTema(<DashboardPage />)
    await screen.findByText('4 de 4 completados')

    await expectSinViolacionesAxe(container)
  })
})
