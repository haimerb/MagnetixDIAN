import { useCallback } from 'react'
import { useAuth } from './useAuth'

export const ROLE_ADMIN = 'ROLE_ADMIN'

export function usePermisos() {
  const { sesion } = useAuth()
  const hasRolePorSesion = useCallback((rol: string) => sesion?.roles.includes(rol) ?? false, [sesion])

  return {
    sesion,
    hasRole: hasRolePorSesion,
    isAdmin: sesion?.roles.includes(ROLE_ADMIN) ?? false,
  }
}
