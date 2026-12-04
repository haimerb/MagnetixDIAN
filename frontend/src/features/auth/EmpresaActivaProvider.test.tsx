import { fireEvent, render, screen, waitFor } from '@testing-library/react'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { api, listarPeriodosContables } from '../../api/client'
import { EmpresaActivaProvider } from './EmpresaActivaProvider'
import { useEmpresaOperacion } from './useEmpresaOperacion'

vi.mock('../../api/client', () => ({
  api: { get: vi.fn() },
  listarPeriodosContables: vi.fn(),
}))

const { sesionMock } = vi.hoisted(() => ({
  sesionMock: {
    username: 'admin',
    roles: ['ROLE_ADMIN'],
    empresaId: null as number | null,
  },
}))

vi.mock('./useAuth', () => ({
  useAuth: () => ({ sesion: sesionMock }),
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
    vi.mocked(api.get).mockResolvedValue({
      data: [
        {
          id: 1,
          nit: '900123456',
          razonSocial: 'Empresa Uno',
          regimen: 'COMUN',
          tipoDocumento: 'NIT',
          granContribuyente: false,
          direccion: null,
          ciudad: null,
          departamento: null,
          codigoDane: null,
          email: null,
          createdAt: '2026-01-01',
        },
        {
          id: 2,
          nit: '900654321',
          razonSocial: 'Empresa Dos',
          regimen: 'COMUN',
          tipoDocumento: 'NIT',
          granContribuyente: false,
          direccion: null,
          ciudad: null,
          departamento: null,
          codigoDane: null,
          email: null,
          createdAt: '2026-01-01',
        },
      ],
    })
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
