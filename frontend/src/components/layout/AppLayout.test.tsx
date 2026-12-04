import { fireEvent, render, screen, waitFor, within } from '@testing-library/react'
import { MemoryRouter, Route, Routes, useLocation, useNavigate } from 'react-router-dom'
import { describe, expect, it, vi } from 'vitest'
import AppLayout from './AppLayout'

vi.mock('../../features/auth/useAuth', () => ({
  useAuth: () => ({
    sesion: { username: 'admin', roles: ['ROLE_ADMIN'] },
    logout: vi.fn(),
  }),
  hasRole: (sesion: { roles: string[] } | null, rol: string) =>
    sesion?.roles.includes(rol) ?? false,
}))

vi.mock('../../theme/useThemeMode', () => ({
  useThemeMode: () => ({ mode: 'light', alternar: vi.fn(), branding: undefined }),
}))

vi.mock('../../features/auth/useEmpresaOperacion', () => ({
  useEmpresaOperacion: () => ({
    empresaId: 1,
    empresa: { id: 1, nombre: 'Magnetix SAS', nit: '900123456' },
    empresas: [{ id: 1, nombre: 'Magnetix SAS', nit: '900123456' }],
    cargando: false,
    seleccionarEmpresa: vi.fn(),
    periodos: [
      {
        id: 1,
        anio: 2026,
        mes: 1,
        fechaDesde: '2026-01-01',
        fechaHasta: '2026-01-31',
        estado: 'ABIERTO',
      },
    ],
    periodoId: 1,
    periodo: {
      id: 1,
      anio: 2026,
      mes: 1,
      fechaDesde: '2026-01-01',
      fechaHasta: '2026-01-31',
      estado: 'ABIERTO',
    },
    cargandoPeriodos: false,
    seleccionarPeriodo: vi.fn(),
  }),
}))

function Navegador() {
  const navigate = useNavigate()
  return <button onClick={() => navigate('/app/facturacion')}>Ir a facturación</button>
}

function RutaActual() {
  const location = useLocation()
  return <div data-testid="ruta">{location.pathname}</div>
}

function renderLayout() {
  return render(
    <MemoryRouter initialEntries={['/app/erp/ventas']}>
      <Routes>
        <Route
          path="/app/*"
          element={
            <>
              <AppLayout />
              <Navegador />
              <RutaActual />
            </>
          }
        />
      </Routes>
    </MemoryRouter>,
  )
}

describe('AppLayout', () => {
  it('colapsa y expande el menú lateral', () => {
    renderLayout()

    expect(screen.getByText('Facturación')).toBeInTheDocument()
    fireEvent.click(screen.getByRole('button', { name: 'Contraer menú lateral' }))
    expect(screen.queryByText('Facturación')).not.toBeInTheDocument()

    fireEvent.click(screen.getByRole('button', { name: 'Expandir menú lateral' }))
    expect(screen.getByText('Facturación')).toBeInTheDocument()
  })

  it('abre el submenú ERP cuando la ruta es ERP y navega a un hijo', () => {
    renderLayout()

    const submenuErp = screen.getByRole('list', { name: 'Submenú ERP' })
    expect(within(submenuErp).getByRole('link', { name: 'Compras' })).toBeInTheDocument()
    fireEvent.click(within(submenuErp).getByRole('link', { name: 'Compras' }))

    expect(screen.getByTestId('ruta')).toHaveTextContent('/app/erp/compras')
  })

  it('cierra el submenú ERP al cambiar de ruta', async () => {
    renderLayout()

    const submenuErp = screen.getByRole('list', { name: 'Submenú ERP' })
    expect(within(submenuErp).getByRole('link', { name: 'Compras' })).toBeInTheDocument()
    fireEvent.click(screen.getByText('Ir a facturación'))
    await waitFor(() =>
      expect(screen.queryByRole('list', { name: 'Submenú ERP' })).not.toBeInTheDocument(),
    )
  })

  it('abre la paleta de comandos con Ctrl+K y navega', async () => {
    renderLayout()

    fireEvent.keyDown(window, { key: 'k', ctrlKey: true })
    const dialogo = screen.getByRole('dialog')
    fireEvent.change(within(dialogo).getByLabelText('Buscar módulo'), {
      target: { value: 'contab' },
    })
    fireEvent.click(within(dialogo).getByText('Contabilidad'))

    expect(screen.getByTestId('ruta')).toHaveTextContent('/app/contabilidad')
    await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument())
  })

  it('abre y cierra el cajón de navegación móvil', async () => {
    renderLayout()

    expect(screen.queryByRole('button', { name: 'Cerrar menú' })).not.toBeInTheDocument()
    fireEvent.click(screen.getByRole('button', { name: 'Abrir menú de navegación' }))
    expect(await screen.findByRole('button', { name: 'Cerrar menú' })).toBeVisible()

    fireEvent.click(screen.getByRole('button', { name: 'Cerrar menú' }))
    await waitFor(() =>
      expect(screen.queryByRole('button', { name: 'Cerrar menú' })).not.toBeInTheDocument(),
    )
  })

  it('muestra migas y selectores globales', () => {
    renderLayout()

    const migas = screen.getByRole('navigation', { name: 'Ruta de navegación' })
    expect(within(migas).getByText('Ventas')).toHaveAttribute('aria-current', 'page')

    expect(screen.getByRole('combobox', { name: /Empresa activa/ })).toBeInTheDocument()
    expect(screen.getByRole('combobox', { name: /Periodo contable activo/ })).toBeInTheDocument()
  })
})
