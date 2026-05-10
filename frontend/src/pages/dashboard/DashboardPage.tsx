import { useNavigate } from 'react-router'
import { useTranslation } from 'react-i18next'
import { ArrowRight, Archive, Image, Layers, Settings, Tags, Users } from 'lucide-react'
import { Button } from '../../components/common/Button'

const cards = [
  {
    key: 'collections',
    icon: Layers,
    to: '/collections',
  },
  {
    key: 'items',
    icon: Image,
    to: '/items',
  },
  {
    key: 'authors',
    icon: Users,
    to: '/authors',
  },
  {
    key: 'groups',
    icon: Tags,
    to: '/groups',
  },
  {
    key: 'loans',
    icon: Archive,
    to: '/loans',
  },
  {
    key: 'settings',
    icon: Settings,
    to: '/settings',
  },
] as const

export default function DashboardPage() {
  const { t } = useTranslation()
  const navigate = useNavigate()

  return (
    <div className="max-w-6xl">
      <div className="mb-8">
        <p className="text-xs font-semibold text-slate-400 uppercase tracking-wide mb-2">
          {t('dashboard.eyebrow')}
        </p>
        <h1 className="text-2xl font-bold text-slate-900 mb-2">
          {t('dashboard.title')}
        </h1>
        <p className="text-sm text-slate-500 max-w-2xl">
          {t('dashboard.subtitle')}
        </p>
      </div>

      <div className="grid grid-cols-[repeat(auto-fit,minmax(240px,1fr))] gap-4">
        {cards.map(({ key, icon: Icon, to }) => (
          <section
            key={key}
            className="flex flex-col min-h-48 p-5 bg-white border border-slate-200 rounded-xl hover:border-slate-300 hover:shadow-sm transition-all"
          >
            <div className="flex items-start justify-between gap-4 mb-4">
              <div className="flex items-center justify-center size-10 rounded-xl bg-slate-100">
                <Icon size={20} className="text-slate-700" />
              </div>
              <span className="text-[10px] font-medium text-slate-400 uppercase tracking-wide bg-slate-50 px-2 py-1 rounded-full">
                {t('dashboard.preparing')}
              </span>
            </div>

            <h2 className="text-sm font-semibold text-slate-900 mb-2">
              {t(`dashboard.cards.${key}.title`)}
            </h2>
            <p className="text-sm text-slate-500 mb-5 flex-1">
              {t(`dashboard.cards.${key}.description`)}
            </p>

            <Button
              size="sm"
              variant="primary"
              rightIcon={<ArrowRight size={14} />}
              onClick={() => navigate(to)}
            >
              {t('dashboard.actions.open')}
            </Button>
          </section>
        ))}
      </div>
    </div>
  )
}
