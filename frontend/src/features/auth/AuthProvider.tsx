import { useCallback, useEffect, useState } from 'react'
import type { ReactNode } from 'react'
import { api, clearTokens, EVENTO_SESION, saveTokens, session } from '../../api/client'
import type { LoginResponse, PerfilUsuario, CambiarEmpresaResponse } from '../../api/client'
import { AuthContext } from './AuthContext'
import type { Sesion } from './AuthContext'

function perfilSesion(p: PerfilUsuario): Sesion {
  return {
    username: p.username,
    roles: p.roles,
    empresaId: p.empresaId,
    empresaRazonSocial: p.empresaRazonSocial,
    empresaNit: p.empresaNit,
    empresas: p.empresas ?? [],
    empresaActualId: p.empresaActualId ?? p.empresaId,
  }
}

export function AuthProvider({ children }: { children: ReactNode }) {
  const [sesion, setSesion] = useState<Sesion | null>(session)

  const obtenerPerfil = useCallback(
    () => api.get<PerfilUsuario>('/auth/me').then((res) => perfilSesion(res.data)),
    [],
  )

  useEffect(() => {
    if (!session()) return
    obtenerPerfil().then(setSesion).catch(() => undefined)
  }, [obtenerPerfil])

  const login = useCallback(
    async (username: string, password: string) => {
      const { data } = await api.post<LoginResponse>('/auth/login', { username, password })
      saveTokens(data.accessToken, data.refreshToken)
      setSesion({ username: data.username, roles: data.roles, empresaId: null, empresas: [], empresaActualId: null })
      window.dispatchEvent(new CustomEvent(EVENTO_SESION))
      obtenerPerfil().then(setSesion).catch(() => undefined)
    },
    [obtenerPerfil],
  )

  const logout = useCallback(() => {
    const refresh = localStorage.getItem('magnetixdian_refresh')
    if (refresh) {
      api.post('/auth/logout', { refreshToken: refresh }).catch(() => undefined)
    }
    clearTokens()
    setSesion(null)
    window.dispatchEvent(new CustomEvent(EVENTO_SESION))
  }, [])

  const cambiarEmpresa = useCallback(
    async (empresaId: number) => {
      const { data } = await api.post<CambiarEmpresaResponse>('/auth/empresas/cambiar', { empresaId })
      saveTokens(data.accessToken, data.refreshToken)
      setSesion((prev) => prev ? { ...prev, empresaId: data.empresaActualId, empresaActualId: data.empresaActualId } : null)
      window.dispatchEvent(new CustomEvent(EVENTO_SESION))
      obtenerPerfil().then(setSesion).catch(() => undefined)
    },
    [obtenerPerfil],
  )

  return <AuthContext.Provider value={{ sesion, login, logout, cambiarEmpresa }}>{children}</AuthContext.Provider>
}