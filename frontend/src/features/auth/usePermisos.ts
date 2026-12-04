import { useCallback } from 'react'
import { useAuth } from './useAuth'
import { hasRole } from './useAuth'

export const ROLE_ADMIN = 'ROLE_ADMIN'

export function usePermisos() {
  const { sesion } = useAuth()
  const hasRolePorSesion = useCallback((rol: string) => hasRole(sesion, rol), [sesion])

  return {
    sesion,
    hasRole: hasRolePorSesion,
    isAdmin: hasRole(sesion, ROLE_ADMIN),
  }
}
