import { useCallback, useEffect, useMemo, useState } from 'react'
import type { ReactNode } from 'react'
import { api, listarPeriodosContables } from '../../api/client'
import type { EmpresaAdmin, PeriodoContable } from '../../api/client'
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

function opcionDesdeAdmin(empresa: EmpresaAdmin): EmpresaOpcion {
  return { id: empresa.id, nombre: empresa.razonSocial, nit: empresa.nit }
}

export function EmpresaActivaProvider({ children }: { children: ReactNode }) {
  const { sesion } = useAuth()
  const esAdmin = sesion?.roles?.includes('ROLE_ADMIN') ?? false
  const [empresas, setEmpresas] = useState<EmpresaOpcion[]>([])
  const [empresaId, setEmpresaId] = useState<number | null>(
    sesion?.empresaId ?? leerNumero(CLAVE_EMPRESA),
  )
  const [cargando, setCargando] = useState(true)
  const [periodos, setPeriodos] = useState<PeriodoContable[]>([])
  const [periodoId, setPeriodoId] = useState<number | null>(null)
  const [cargandoPeriodos, setCargandoPeriodos] = useState(false)

  useEffect(() => {
    let activo = true

    if (!sesion) {
      setEmpresas([])
      setEmpresaId(null)
      setCargando(false)
      return () => {
        activo = false
      }
    }

    if (!esAdmin) {
      const id = sesion.empresaId
      setEmpresas(
        id == null
          ? []
          : [
              {
                id,
                nombre: sesion.empresaRazonSocial?.trim() || `Empresa ${id}`,
                nit: sesion.empresaNit ?? null,
              },
            ],
      )
      setEmpresaId(id)
      setCargando(false)
      return () => {
        activo = false
      }
    }

    setCargando(true)
    api
      .get<EmpresaAdmin[]>('/admin/empresas', { skipGlobalError: true })
      .then((res) => {
        if (!activo) return
        const lista = res.data.map(opcionDesdeAdmin)
        setEmpresas(lista)
        setEmpresaId((actual) => {
          const candidatos = [sesion.empresaId, actual, leerNumero(CLAVE_EMPRESA)]
          return (
            candidatos.find((id) => id != null && lista.some((e) => e.id === id)) ??
            lista[0]?.id ??
            null
          )
        })
      })
      .catch(() => {
        if (!activo) return
        setEmpresas([])
        setEmpresaId(sesion.empresaId ?? null)
      })
      .finally(() => {
        if (activo) setCargando(false)
      })

    return () => {
      activo = false
    }
  }, [esAdmin, sesion])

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

  const seleccionarEmpresa = useCallback((id: number | null) => {
    setEmpresaId(id)
    guardarNumero(CLAVE_EMPRESA, id)
  }, [])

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
