import { useContext } from 'react'
import { EmpresaActivaContext } from './EmpresaActivaContext'

export function useEmpresaActiva() {
  const contexto = useContext(EmpresaActivaContext)
  if (!contexto) throw new Error('useEmpresaActiva debe usarse dentro de EmpresaActivaProvider')
  return { empresaId: contexto.empresaId, cargando: contexto.cargando }
}
