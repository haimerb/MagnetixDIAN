import { createContext } from 'react'
import type { PeriodoContable } from '../../api/client'

export type EmpresaOpcion = {
  id: number
  nombre: string
  nit: string | null
}

export type EmpresaActivaContextValue = {
  empresaId: number | null
  empresa: EmpresaOpcion | null
  empresas: EmpresaOpcion[]
  cargando: boolean
  seleccionarEmpresa: (empresaId: number | null) => void
  periodos: PeriodoContable[]
  periodoId: number | null
  periodo: PeriodoContable | null
  cargandoPeriodos: boolean
  seleccionarPeriodo: (periodoId: number | null) => void
}

export const EmpresaActivaContext = createContext<EmpresaActivaContextValue | undefined>(undefined)
