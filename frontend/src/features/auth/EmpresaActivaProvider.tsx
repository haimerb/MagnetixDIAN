import { useCallback, useEffect, useMemo, useRef, useState } from 'react'
import type { ReactNode } from 'react'
import { listarMisEmpresas, listarPeriodosContables, EVENTO_SESION } from '../../api/client'
import type { PeriodoContable } from '../../api/client'
import { EmpresaActivaContext } from './EmpresaActivaContext'
import type { EmpresaOpcion } from './EmpresaActivaContext'
import { useAuth } from './useAuth'

const CLAVE_EMPRESA = 'magnetixdian_empresa_activa'
const CLAVE_PERIODO = 'magnetixdian_periodo_activo'

function leerNumero(clave: string) {
  const valor = Number(localStorage.getItem(clave))
  return Number.isInteger(valor) && valor > 0 ? valor : null
}

function guardarNumero(clave: string, valor: number | null) {
  if (valor == null) localStorage.removeItem(clave)
  else localStorage.setItem(clave, String(valor))
}

function opcionDesdeAcceso(empresa: { id: number; nit: string; razonSocial: string; rolEmpresa: string; esPrincipal: boolean }): EmpresaOpcion {
  return { id: empresa.id, nombre: empresa.razonSocial, nit: empresa.nit }
}

export function EmpresaActivaProvider({ children }: { children: ReactNode }) {
  const { sesion, cambiarEmpresa: authCambiarEmpresa } = useAuth()
  const [empresas, setEmpresas] = useState<EmpresaOpcion[]>([])
  const [empresaId, setEmpresaId] = useState<number | null>(
    sesion?.empresaActualId ?? sesion?.empresaId ?? leerNumero(CLAVE_EMPRESA),
  )
  const [cargando, setCargando] = useState(true)
  const [periodos, setPeriodos] = useState<PeriodoContable[]>([])
  const [periodoId, setPeriodoId] = useState<number | null>(null)
  const [cargandoPeriodos, setCargandoPeriodos] = useState(false)

  // Track if we're in the middle of a token refresh to avoid re-fetching
  const isRefreshingRef = useRef(false)
  const empresasLoadedRef = useRef(false)

  // Listen for session events (logout, token refresh)
  useEffect(() => {
    const handleSesion = (e: CustomEvent) => {
      const detail = e.detail
      if (detail?.type === 'logout') {
        isRefreshingRef.current = true
        setEmpresas([])
        setEmpresaId(null)
        empresasLoadedRef.current = false
        setCargando(true)
        // Reset after a short delay to allow new session to load
        setTimeout(() => {
          isRefreshingRef.current = false
          empresasLoadedRef.current = false
        }, 500)
      }
    }

    window.addEventListener(EVENTO_SESION, handleSesion as EventListener)
    return () => window.removeEventListener(EVENTO_SESION, handleSesion as EventListener)
  }, [])

  useEffect(() => {
    let activo = true

    if (!sesion) {
      setEmpresas([])
      setEmpresaId(null)
      setCargando(false)
      empresasLoadedRef.current = false
      return () => {
        activo = false
      }
    }

    // Skip if we're in the middle of a token refresh
    if (isRefreshingRef.current) {
      return () => { activo = false }
    }

    // Skip if already loaded and session hasn't really changed
    if (empresasLoadedRef.current && empresas.length > 0 && empresaId) {
      setCargando(false)
      return () => { activo = false }
    }

    setCargando(true)
    listarMisEmpresas()
      .then((lista) => {
        if (!activo) return
        const empresasMapeadas = lista.map(opcionDesdeAcceso)
        setEmpresas(empresasMapeadas)
        setEmpresaId((actual) => {
          const candidatos = [sesion.empresaActualId, sesion.empresaId, actual, leerNumero(CLAVE_EMPRESA)]
          return (
            candidatos.find((id) => id != null && empresasMapeadas.some((e) => e.id === id)) ??
            empresasMapeadas[0]?.id ??
            null
          )
        })
        empresasLoadedRef.current = true
      })
      .catch(() => {
        if (!activo) return
        // Fallback: usar datos de la sesión
        if (sesion.empresas && sesion.empresas.length > 0) {
          const empresasMapeadas = sesion.empresas.map(opcionDesdeAcceso)
          setEmpresas(empresasMapeadas)
          setEmpresaId((actual) => {
            const candidatos = [sesion.empresaActualId, sesion.empresaId, actual, leerNumero(CLAVE_EMPRESA)]
            return (
              candidatos.find((id) => id != null && empresasMapeadas.some((e) => e.id === id)) ??
              empresasMapeadas[0]?.id ??
              null
            )
          })
        } else if (sesion.empresaId) {
          setEmpresas([
            {
              id: sesion.empresaId,
              nombre: sesion.empresaRazonSocial?.trim() || `Empresa ${sesion.empresaId}`,
              nit: sesion.empresaNit ?? null,
            },
          ])
          setEmpresaId(sesion.empresaId)
        } else {
          setEmpresas([])
          setEmpresaId(null)
        }
        empresasLoadedRef.current = true
      })
      .finally(() => {
        if (activo) setCargando(false)
      })

    return () => {
      activo = false
    }
  // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [sesion, empresaId])

  useEffect(() => {
    let activo = true

    if (empresaId == null) {
      setPeriodos([])
      setPeriodoId(null)
      setCargandoPeriodos(false)
      return () => {
        activo = false
      }
    }

    setPeriodos([])
    setPeriodoId(null)
    setCargandoPeriodos(true)
    listarPeriodosContables(empresaId)
      .then((lista) => {
        if (!activo) return
        setPeriodos(lista)
        setPeriodoId(() => {
          const guardado = leerNumero(`${CLAVE_PERIODO}:${empresaId}`)
          return (
            [guardado].find((id) => id != null && lista.some((p) => p.id === id)) ??
            lista.find((p) => p.estado === 'ABIERTO')?.id ??
            lista[0]?.id ??
            null
          )
        })
      })
      .catch(() => {
        if (!activo) return
        setPeriodos([])
        setPeriodoId(null)
      })
      .finally(() => {
        if (activo) setCargandoPeriodos(false)
      })

    return () => {
      activo = false
    }
  }, [empresaId])

  const seleccionarEmpresa = useCallback(
    async (id: number | null) => {
      if (id == null) {
        setEmpresaId(null)
        guardarNumero(CLAVE_EMPRESA, null)
        return
      }
      try {
        // Cambiar empresa en el backend (genera nuevo access token)
        await authCambiarEmpresa(id)
        setEmpresaId(id)
        guardarNumero(CLAVE_EMPRESA, id)
      } catch (error) {
        console.error('Error al cambiar empresa:', error)
        throw error
      }
    },
    [authCambiarEmpresa],
  )

  const seleccionarPeriodo = useCallback(
    (id: number | null) => {
      setPeriodoId(id)
      if (empresaId != null) guardarNumero(`${CLAVE_PERIODO}:${empresaId}`, id)
    },
    [empresaId],
  )

  const empresa = useMemo(
    () => empresas.find((e) => e.id === empresaId) ?? null,
    [empresas, empresaId],
  )
  const periodo = useMemo(
    () => periodos.find((p) => p.id === periodoId) ?? null,
    [periodos, periodoId],
  )

  const valor = useMemo(
    () => ({
      empresaId,
      empresa,
      empresas,
      cargando,
      seleccionarEmpresa,
      periodos,
      periodoId,
      periodo,
      cargandoPeriodos,
      seleccionarPeriodo,
    }),
    [
      empresaId,
      empresa,
      empresas,
      cargando,
      seleccionarEmpresa,
      periodos,
      periodoId,
      periodo,
      cargandoPeriodos,
      seleccionarPeriodo,
    ],
  )

  return <EmpresaActivaContext.Provider value={valor}>{children}</EmpresaActivaContext.Provider>
}