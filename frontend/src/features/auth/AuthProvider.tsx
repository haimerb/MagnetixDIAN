import { useCallback, useEffect, useRef, useState } from 'react'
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
  const cargandoPerfilRef = useRef(false)

  const obtenerPerfil = useCallback(async (): Promise<Sesion | null> => {
    if (cargandoPerfilRef.current) return null
    cargandoPerfilRef.current = true
    try {
      const res = await api.get<PerfilUsuario>('/auth/me')
      return perfilSesion(res.data)
    } catch {
      return null
    } finally {
      cargandoPerfilRef.current = false
    }
  }, [])

  useEffect(() => {
    const handleSesion = (e: CustomEvent) => {
      const detail = e.detail
      if (detail?.type === 'logout') {
        setSesion(null)
      }
    }

    window.addEventListener(EVENTO_SESION, handleSesion as EventListener)

    let activo = true

    const cargarPerfilInicial = async () => {
      if (!session() || cargandoPerfilRef.current) return
      try {
        const perfil = await obtenerPerfil()
        if (activo) setSesion(perfil)
      } catch {
        if (activo) setSesion(null)
      }
    }

    cargarPerfilInicial()

    return () => {
      activo = false
      window.removeEventListener(EVENTO_SESION, handleSesion as EventListener)
    }
  }, [obtenerPerfil])

  const login = useCallback(
    async (username: string, password: string) => {
      const { data } = await api.post<LoginResponse>('/auth/login', { username, password })
      saveTokens(data.accessToken, data.refreshToken)
      setSesion({ username: data.username, roles: data.roles, empresaId: null, empresas: [], empresaActualId: null })
      window.dispatchEvent(new CustomEvent(EVENTO_SESION))
      const perfil = await obtenerPerfil().catch(() => null)
      if (perfil) setSesion(perfil)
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
      const perfil = await obtenerPerfil().catch(() => null)
      if (perfil) setSesion(perfil)
    },
    [obtenerPerfil],
  )

  return <AuthContext.Provider value={{ sesion, login, logout, cambiarEmpresa }}>{children}</AuthContext.Provider>
}
