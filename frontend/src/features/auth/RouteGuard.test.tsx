import { render, screen } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import { describe, expect, it, vi } from 'vitest'
import { AuthContext } from './AuthContext'
import type { Sesion } from './AuthContext'
import RouteGuard from './RouteGuard'

function sesionMock(roles: string[], empresaId = 1): Sesion {
  return {
    username: 'admin',
    roles,
    empresaId,
    empresas: [{ id: empresaId, nit: '900', razonSocial: 'Empresa Test', rolEmpresa: 'USUARIO', esPrincipal: true }],
    empresaActualId: empresaId,
  }
}

function renderGuard(sesion: Sesion | null, role?: string) {
  return render(
    <MemoryRouter>
      <AuthContext.Provider value={{ sesion, login: vi.fn(), logout: vi.fn(), cambiarEmpresa: vi.fn() }}>
        <RouteGuard role={role}>
          <div>Contenido protegido</div>
        </RouteGuard>
      </AuthContext.Provider>
    </MemoryRouter>,
  )
}

describe('RouteGuard', () => {
  it('muestra contenido autenticado sin rol requerido', () => {
    renderGuard(sesionMock(['ROLE_USER']))
    expect(screen.getByText('Contenido protegido')).toBeInTheDocument()
  })

  it('oculta contenido sin rol requerido', () => {
    renderGuard(sesionMock(['ROLE_USER']), 'ROLE_ADMIN')
    expect(screen.queryByText('Contenido protegido')).not.toBeInTheDocument()
  })

  it('muestra contenido con rol requerido', () => {
    renderGuard(sesionMock(['ROLE_ADMIN']), 'ROLE_ADMIN')
    expect(screen.getByText('Contenido protegido')).toBeInTheDocument()
  })
})
