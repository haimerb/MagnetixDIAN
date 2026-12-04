import { useContext } from 'react'
import { EmpresaActivaContext } from './EmpresaActivaContext'

export function useEmpresaOperacion() {
  const contexto = useContext(EmpresaActivaContext)
  if (!contexto) {
    throw new Error('useEmpresaOperacion debe usarse dentro de EmpresaActivaProvider')
  }
  return contexto
}
