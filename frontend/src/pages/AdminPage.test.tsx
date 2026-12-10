import { render, screen } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'
import { AuthContext } from '../features/auth/AuthContext'
import type { Sesion } from '../features/auth/AuthContext'
import AdminPage from './AdminPage'

vi.mock('../components/admin/UsuariosPanel', () => ({ default: () => <div>UsuariosPanel</div> }))
vi.mock('../components/admin/AuditoriaPanel', () => ({ default: () => <div>AuditoriaPanel</div> }))
vi.mock('../components/admin/CalendarioPanel', () => ({ default: () => <div>CalendarioPanel</div> }))
vi.mock('../components/admin/EmpresasPanel', () => ({ default: () => <div>EmpresasPanel</div> }))
vi.mock('../components/admin/EnviosPanel', () => ({ default: () => <div>EnviosPanel</div> }))
vi.mock('../components/admin/ExogenaAdminPanel', () => ({ default: () => <div>ExogenaAdminPanel</div> }))
vi.mock('./BrandingPage', () => ({ default: () => <div>BrandingPage</div> }))
vi.mock('./IntegracionesPage', () => ({ default: () => <div>IntegracionesPage</div> }))
vi.mock('./SuscripcionPage', () => ({ default: () => <div>SuscripcionPage</div> }))

function sesionMock(roles: string[], empresaId = 1): Sesion {
  return {
    username: 'admin',
    roles,
    empresaId,
    empresas: [{ id: empresaId, nit: '900', razonSocial: 'Empresa Test', rolEmpresa: 'USUARIO', esPrincipal: true }],
    empresaActualId: empresaId,
  }
}

function renderAdmin(sesion: Sesion) {
  return render(
    <AuthContext.Provider value={{ sesion, login: vi.fn(), logout: vi.fn(), cambiarEmpresa: vi.fn() }}>
      <AdminPage />
    </AuthContext.Provider>,
  )
}

describe('AdminPage', () => {
  it('oculta acciones y pestañas admin sin ROLE_ADMIN', () => {
    renderAdmin(sesionMock(['ROLE_CONTADOR']))

    expect(screen.queryByRole('tab', { name: 'Usuarios' })).not.toBeInTheDocument()
    expect(screen.queryByRole('tab', { name: 'Administración' })).not.toBeInTheDocument()
    expect(screen.queryByRole('tab', { name: 'Exógena' })).not.toBeInTheDocument()
    expect(screen.queryByText('UsuariosPanel')).not.toBeInTheDocument()
    expect(screen.getByRole('tab', { name: 'Identidad visual' })).toBeInTheDocument()
  })

  it('muestra acciones admin con ROLE_ADMIN', () => {
    renderAdmin(sesionMock(['ROLE_ADMIN']))

    expect(screen.getByRole('tab', { name: 'Usuarios' })).toBeInTheDocument()
    expect(screen.getByRole('tab', { name: 'Administración' })).toBeInTheDocument()
    expect(screen.getByRole('tab', { name: 'Exógena' })).toBeInTheDocument()
    expect(screen.getByText('UsuariosPanel')).toBeInTheDocument()
  })
})
