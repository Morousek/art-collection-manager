import { NavLink, Outlet, useLocation, useNavigate } from 'react-router'
import { useMutation, useQueryClient } from '@tanstack/react-query'
import { useTranslation } from 'react-i18next'
import {
  LayoutDashboard,
  Layers,
  Image,
  Users,
  Tags,
  File,
  Archive,
  Settings,
  User,
  LogOut,
  Search,
  ChevronRight,
} from 'lucide-react'
import { authApi } from '../api/auth.api'
import { QUERY_KEYS } from '../constants/queryKeys'
import { toast } from '../hooks/useToast'
import { useMe } from '../hooks/useMe'
import { usePageHeaderState } from '../contexts/pageHeaderContext'
import { PageHeaderProvider } from '../contexts/PageHeaderContext.tsx'
import CollectionsSidebarTree from '../components/collections/CollectionsSidebarTree'

const NAV_ITEMS = [
  { to: '/dashboard',   labelKey: 'nav.dashboard',   icon: LayoutDashboard },
  { to: '/collections', labelKey: 'nav.collections',  icon: Layers },
  { to: '/items',       labelKey: 'nav.items',        icon: Image },
  { to: '/authors',     labelKey: 'nav.authors',      icon: Users },
  { to: '/groups',      labelKey: 'nav.groups',       icon: Tags },
  { to: '/documents',   labelKey: 'nav.documents',    icon: File },
  { to: '/loans',       labelKey: 'nav.loans',        icon: Archive },
]

const ALL_ROUTES = [...NAV_ITEMS, { to: '/settings', labelKey: 'nav.settings' }]

const navItemClass = ({ isActive }: { isActive: boolean }) =>
  `flex items-center gap-2.5 h-10 px-3 rounded-lg text-xs font-medium transition-colors ${
    isActive ? 'bg-slate-900 text-white' : 'text-slate-600 hover:bg-slate-100'
  }`

function AppLayoutInner() {
  const { t } = useTranslation()
  const location = useLocation()
  const navigate = useNavigate()
  const queryClient = useQueryClient()

  const { data: user } = useMe()
  const { breadcrumbs } = usePageHeaderState()

  const { mutate: logout, isPending } = useMutation({
    mutationFn: authApi.logout,
    onSuccess: () => {
      queryClient.removeQueries({ queryKey: QUERY_KEYS.me })
      toast({ variant: 'success', description: t('auth.logout.successToast') })
      navigate('/login')
    },
  })

  const isCollectionsRoute = location.pathname.startsWith('/collections')
  const currentRoute = ALL_ROUTES.find(({ to }) => location.pathname.startsWith(to))
  const pageTitle = currentRoute ? t(currentRoute.labelKey) : ''

  return (
    <div className="flex h-screen bg-slate-50">
      {/* Sidebar */}
      <aside className="w-60 flex flex-col bg-white border-r border-slate-200 shrink-0">
        <div className="h-20 flex flex-col justify-center gap-3 px-6 border-b border-slate-200 shrink-0">
          <div className="flex items-center gap-4">
            <div className="flex items-center justify-center size-6 bg-slate-900 rounded-md shrink-0">
              <Layers size={16} className="text-white" />
            </div>
            <span className="text-xs font-bold">{t('app.name')}</span>
          </div>
          <span className="text-[10px] text-slate-600">{user?.organizationName}</span>
        </div>

        <nav className="flex-1 flex flex-col gap-1 px-2 py-4 overflow-y-auto">
          {isCollectionsRoute ? (
            <CollectionsSidebarTree />
          ) : (
            NAV_ITEMS.map(({ to, labelKey, icon: Icon }) => (
              <NavLink key={to} to={to} className={navItemClass}>
                <Icon size={16} className="shrink-0" />
                {t(labelKey)}
              </NavLink>
            ))
          )}
        </nav>

        <div className="border-t border-slate-200 flex flex-col gap-1 px-1 py-3 shrink-0">
          <NavLink to="/settings" className={navItemClass}>
            <Settings size={16} className="shrink-0" />
            {t('nav.settings')}
          </NavLink>

          <div className="flex items-center justify-between h-10 px-3 rounded-lg">
            <div className="flex items-center gap-2 min-w-0">
              <User size={16} className="text-slate-600 shrink-0" />
              <div className="flex flex-col min-w-0">
                <span className="text-xs font-medium text-slate-900 truncate">
                  {user?.firstName} {user?.lastName}
                </span>
                <span className="text-[10px] text-slate-600">
                  {t(`roles.${user?.role}`, { defaultValue: user?.role })}
                </span>
              </div>
            </div>
            <button
              onClick={() => logout()}
              disabled={isPending}
              className="text-slate-600 hover:text-slate-900 transition-colors disabled:opacity-50 shrink-0 ml-2"
              aria-label={t('nav.logout')}
            >
              <LogOut size={16} />
            </button>
          </div>
        </div>
      </aside>

      {/* Main */}
      <div className="flex flex-col flex-1 min-w-0 overflow-hidden">
        <header className="h-14 flex items-center justify-between px-6 bg-white border-b border-slate-200 shrink-0">
          <div className="flex items-center gap-1.5 min-w-0">
            {breadcrumbs && breadcrumbs.length > 0 ? (
              breadcrumbs.map((crumb, i) => (
                <div key={i} className="flex items-center gap-1.5">
                  {i > 0 && <ChevronRight size={12} className="text-slate-300 shrink-0" />}
                  {crumb.to ? (
                    <NavLink
                      to={crumb.to}
                      className="text-sm text-slate-500 hover:text-slate-700 transition-colors truncate"
                    >
                      {crumb.label}
                    </NavLink>
                  ) : (
                    <span className="text-sm font-medium text-slate-900 truncate">
                      {crumb.label}
                    </span>
                  )}
                </div>
              ))
            ) : (
              <span className="text-base font-medium text-slate-900">{pageTitle}</span>
            )}
          </div>

          <div className="flex items-center gap-3 shrink-0">
            <div id="page-header-actions" className="flex items-center" />
            <div className="flex items-center gap-2 px-2 py-1.5 border border-slate-200 rounded-lg w-[150px]">
              <Search size={14} className="text-slate-300 shrink-0" />
              <span className="text-xs text-slate-300">{t('nav.searchPlaceholder')}</span>
            </div>
          </div>
        </header>

        <main className="flex-1 overflow-auto p-6">
          <Outlet />
        </main>
      </div>
    </div>
  )
}

export default function AppLayout() {
  return (
    <PageHeaderProvider>
      <AppLayoutInner />
    </PageHeaderProvider>
  )
}
