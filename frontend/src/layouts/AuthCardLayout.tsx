import { Outlet } from 'react-router'

export default function AuthCardLayout() {
  return (
    <div className="min-h-screen bg-slate-50 flex items-center justify-center p-4">
      <div className="w-full max-w-sm bg-white rounded-2xl border border-slate-200 shadow-sm p-8">
        <Outlet />
      </div>
    </div>
  )
}
