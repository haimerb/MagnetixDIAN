import { fireEvent, render, screen } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import { describe, expect, it, vi } from 'vitest'
import PaletaComandos from './PaletaComandos'

const estado = vi.hoisted(() => ({ roles: [] as string[] }))

vi.mock('../../features/auth/useAuth', () => ({
  hasRole: (sesion: { roles: string[] } | null, rol: string) => sesion?.roles.includes(rol) ?? false,
  useAuth: () => ({ sesion: { username: 'admin', roles: estado.roles, empresaId: 1 } }),
}))

function renderPaleta(roles: string[]) {
  estado.roles = roles
  return render(
    <MemoryRouter>
      <PaletaComandos abierto onCerrar={vi.fn()} />
    </MemoryRouter>,
  )
}

describe('PaletaComandos', () => {
  it('oculta Admin sin ROLE_ADMIN', () => {
    renderPaleta(['ROLE_USER'])
    fireEvent.change(screen.getByLabelText('Buscar módulo'), { target: { value: 'Admin' } })

    expect(screen.queryByRole('button', { name: 'Admin' })).not.toBeInTheDocument()
  })

  it('muestra Admin con ROLE_ADMIN', () => {
    renderPaleta(['ROLE_ADMIN'])
    fireEvent.change(screen.getByLabelText('Buscar módulo'), { target: { value: 'Admin' } })

    expect(screen.getByRole('button', { name: 'Admin' })).toBeInTheDocument()
  })
})
