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
  // Inicializar sincrónicamente desde el token (localStorage) para que un reload
  // en /app/* no rebote a /login durante el primer render mientras llega /auth/me.
  const [sesion, setSesion] = useState<Sesion | null>(() => session() as Sesion | null)
  const inicializadoRef = useRef(false)

  const obtenerPerfil = useCallback(async (): Promise<Sesion | null> => {
    try {
      const res = await api.get<PerfilUsuario>('/auth/me', { skipGlobalError: true })
      return perfilSesion(res.data)
    } catch {
      return null
    }
  }, [])

  useEffect(() => {
    // Escuchar eventos de logout para limpiar la sesión
    const handleSesion = (e: CustomEvent) => {
      if (e.detail?.type === 'logout') {
        setSesion(null)
      }
    }
    window.addEventListener(EVENTO_SESION, handleSesion as EventListener)
    return () => window.removeEventListener(EVENTO_SESION, handleSesion as EventListener)
  }, [])

  useEffect(() => {
    // Solo cargar una vez, nunca más
    if (inicializadoRef.current) return
    inicializadoRef.current = true

    const cargar = async () => {
      if (!session()) return
      const perfil = await obtenerPerfil()
      setSesion(perfil)
    }
    cargar()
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
