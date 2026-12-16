import { fireEvent, render, screen, waitFor } from '@testing-library/react'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { listarMisEmpresas, listarPeriodosContables, cambiarEmpresaActual } from '../../api/client'
import { EmpresaActivaProvider } from './EmpresaActivaProvider'
import { useEmpresaOperacion } from './useEmpresaOperacion'

vi.mock('../../api/client', () => ({
  listarMisEmpresas: vi.fn(),
  listarPeriodosContables: vi.fn(),
  cambiarEmpresaActual: vi.fn(),
  EVENTO_SESION: 'magnetixdian:sesion',
}))

const { sesionMock } = vi.hoisted(() => ({
  sesionMock: {
    username: 'admin',
    roles: ['ROLE_ADMIN'],
    empresaId: null as number | null,
    empresas: [
      { id: 1, nit: '900123456', razonSocial: 'Empresa Uno', rolEmpresa: 'USUARIO', esPrincipal: true },
      { id: 2, nit: '900654321', razonSocial: 'Empresa Dos', rolEmpresa: 'USUARIO', esPrincipal: false },
    ],
    empresaActualId: 1,
  },
}))

vi.mock('./useAuth', () => ({
  useAuth: () => ({ sesion: sesionMock, cambiarEmpresa: vi.fn() }),
}))

function Consumidor() {
  const { empresa, empresas, cargando, periodos, periodoId, seleccionarEmpresa } =
    useEmpresaOperacion()
  return (
    <div>
      <span data-testid="empresa">{empresa?.nombre ?? 'sin empresa'}</span>
      <span data-testid="cargando">{String(cargando)}</span>
      <span data-testid="total-empresas">{empresas.length}</span>
      <span data-testid="total-periodos">{periodos.length}</span>
      <span data-testid="periodo">{periodoId ?? 'sin periodo'}</span>
      <button onClick={() => seleccionarEmpresa(2)}>Cambiar empresa</button>
    </div>
  )
}

describe('EmpresaActivaProvider', () => {
  beforeEach(() => {
    localStorage.clear()
    vi.mocked(listarMisEmpresas).mockResolvedValue([
      { id: 1, nit: '900123456', razonSocial: 'Empresa Uno', rolEmpresa: 'USUARIO', esPrincipal: true },
      { id: 2, nit: '900654321', razonSocial: 'Empresa Dos', rolEmpresa: 'USUARIO', esPrincipal: false },
    ])
    vi.mocked(listarPeriodosContables).mockImplementation(async (empresaId: number) => [
      {
        id: empresaId === 1 ? 10 : 20,
        anio: 2026,
        mes: 1,
        fechaDesde: '2026-01-01',
        fechaHasta: '2026-01-31',
        estado: 'ABIERTO',
      },
    ])
    vi.mocked(cambiarEmpresaActual).mockResolvedValue({
      accessToken: 'new-access-token',
      refreshToken: 'new-refresh-token',
      username: 'admin',
      roles: ['ROLE_ADMIN'],
      empresaActualId: 2,
    })
  })

  it('carga empresas y periodos, y permite cambiar la empresa activa', async () => {
    render(
      <EmpresaActivaProvider>
        <Consumidor />
      </EmpresaActivaProvider>,
    )

    await waitFor(() => expect(screen.getByTestId('empresa')).toHaveTextContent('Empresa Uno'))
    await waitFor(() => expect(screen.getByTestId('cargando')).toHaveTextContent('false'))
    expect(screen.getByTestId('total-empresas')).toHaveTextContent('2')
    await waitFor(() => expect(screen.getByTestId('periodo')).toHaveTextContent('10'))

    fireEvent.click(screen.getByText('Cambiar empresa'))

    await waitFor(() => expect(screen.getByTestId('empresa')).toHaveTextContent('Empresa Dos'))
    await waitFor(() => expect(screen.getByTestId('periodo')).toHaveTextContent('20'))
    expect(localStorage.getItem('magnetixdian_empresa_activa')).toBe('2')
    expect(listarPeriodosContables).toHaveBeenCalledWith(2)
  })
})
