import { useQuery } from '@tanstack/react-query'
import { Navigate, Outlet } from 'react-router'
import { authApi } from '../api/auth.api'
import { QUERY_KEYS } from '../constants/queryKeys'

export default function ProtectedRoute() {
  const { data, isLoading } = useQuery({
    queryKey: QUERY_KEYS.me,
    queryFn: authApi.getMe,
  })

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
