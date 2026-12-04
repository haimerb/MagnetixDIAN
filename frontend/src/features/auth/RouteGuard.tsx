import { Navigate } from 'react-router-dom'
import { useAuth } from './useAuth'
import { hasRole } from './useAuth'

type Props = {
  role?: string
  children?: React.ReactNode
}

export default function RouteGuard({ role, children }: Props) {
  const { sesion } = useAuth()
  if (!sesion) return <Navigate to="/login" replace />
  if (role && !hasRole(sesion, role)) return <Navigate to="/" replace />
  return <>{children}</>
}
