import { Navigate } from 'react-router-dom'
import { usePermisos } from './usePermisos'

type Props = {
  role?: string
  children?: React.ReactNode
}

export default function RouteGuard({ role, children }: Props) {
  const { sesion, hasRole } = usePermisos()
  if (!sesion) return <Navigate to="/login" replace />
  if (role && !hasRole(role)) return <Navigate to="/" replace />
  return <>{children}</>
}
