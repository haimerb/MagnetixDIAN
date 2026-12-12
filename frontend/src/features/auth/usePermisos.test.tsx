import { render, screen } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'
import { AuthContext } from './AuthContext'
import type { Sesion } from './AuthContext'
import { usePermisos } from './usePermisos'

function sesionMock(roles: string[], empresaId = 1): Sesion {
  return {
    username: 'admin',
    roles,
    empresaId,
    empresas: [{ id: empresaId, nit: '900', razonSocial: 'Empresa Test', rolEmpresa: 'USUARIO', esPrincipal: true }],
    empresaActualId: empresaId,
  }
}

function Probe() {
  const { hasRole, isAdmin } = usePermisos()
  return (
    <>
      <span data-testid="hasRole">{String(hasRole('ROLE_ADMIN'))}</span>
      <span data-testid="isAdmin">{String(isAdmin)}</span>
    </>
  )
}

function renderConSesion(sesion: Sesion | null) {
  return render(
    <AuthContext.Provider value={{ sesion, login: vi.fn(), logout: vi.fn(), cambiarEmpresa: vi.fn() }}>
      <Probe />
    </AuthContext.Provider>,
  )
}

describe('usePermisos', () => {
  it('respeta roles y sin sesión', () => {
    renderConSesion(null)
    expect(screen.getByTestId('hasRole')).toHaveTextContent('false')
    expect(screen.getByTestId('isAdmin')).toHaveTextContent('false')
  })

  it('detecta ROLE_ADMIN', () => {
    renderConSesion(sesionMock(['ROLE_ADMIN']))
    expect(screen.getByTestId('hasRole')).toHaveTextContent('true')
    expect(screen.getByTestId('isAdmin')).toHaveTextContent('true')
  })
})
