import { render, screen } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import { describe, expect, it, vi } from 'vitest'
import { AuthContext } from './AuthContext'
import type { Sesion } from './AuthContext'
import RouteGuard from './RouteGuard'

function renderGuard(sesion: Sesion | null, role?: string) {
  return render(
    <MemoryRouter>
      <AuthContext.Provider value={{ sesion, login: vi.fn(), logout: vi.fn() }}>
        <RouteGuard role={role}>
          <div>Contenido protegido</div>
        </RouteGuard>
      </AuthContext.Provider>
    </MemoryRouter>,
  )
}

describe('RouteGuard', () => {
  it('muestra contenido autenticado sin rol requerido', () => {
    renderGuard({ username: 'admin', roles: ['ROLE_USER'], empresaId: 1 })
    expect(screen.getByText('Contenido protegido')).toBeInTheDocument()
  })

  it('oculta contenido sin rol requerido', () => {
    renderGuard({ username: 'admin', roles: ['ROLE_USER'], empresaId: 1 }, 'ROLE_ADMIN')
    expect(screen.queryByText('Contenido protegido')).not.toBeInTheDocument()
  })

  it('muestra contenido con rol requerido', () => {
    renderGuard({ username: 'admin', roles: ['ROLE_ADMIN'], empresaId: 1 }, 'ROLE_ADMIN')
    expect(screen.getByText('Contenido protegido')).toBeInTheDocument()
  })
})
