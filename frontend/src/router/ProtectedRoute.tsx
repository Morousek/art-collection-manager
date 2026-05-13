import { Navigate, Outlet } from 'react-router'
import { useMe } from '../hooks/useMe'

export default function ProtectedRoute() {
  const { data, isLoading } = useMe()

  if (isLoading) {
    return (
      <div className="min-h-screen flex items-center justify-center">
        <div className="animate-spin rounded-full h-8 w-8 border-b-2 border-slate-900" />
      </div>
    )
  }

  if (!data) {
    return <Navigate to="/login" replace />
  }

  return <Outlet />
}
