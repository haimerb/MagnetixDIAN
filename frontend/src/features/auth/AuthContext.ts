import { createContext } from 'react'

export type EmpresaAcceso = {
  id: number
  nit: string
  razonSocial: string
  rolEmpresa: string
  esPrincipal: boolean
}

export type Sesion = {
  username: string
  roles: string[]
  empresaId: number | null
  empresaRazonSocial?: string | null
  empresaNit?: string | null
  empresas: EmpresaAcceso[]
  empresaActualId: number | null
}

export type AuthContextValue = {
  sesion: Sesion | null
  login: (username: string, password: string) => Promise<void>
  logout: () => void
  cambiarEmpresa: (empresaId: number) => Promise<void>
}

export const AuthContext = createContext<AuthContextValue | undefined>(undefined)