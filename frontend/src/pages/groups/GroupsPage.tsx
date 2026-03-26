import { useState } from 'react'
import { useNavigate } from 'react-router'
import { useTranslation } from 'react-i18next'
import { Plus, Tags } from 'lucide-react'
import { useGroups } from '../../hooks/groups/useGroups'
import { usePageHeader } from '../../hooks/usePageHeader'
import { Button } from '../../components/common/Button'
import { HeaderActions } from '../../components/common/HeaderActions'
import Pagination from '../../components/common/Pagination'
import CreateGroupDialog from '../../components/groups/CreateGroupDialog'

export default function GroupsPage() {
  const { t } = useTranslation()
  const navigate = useNavigate()
  const [dialogOpen, setDialogOpen] = useState(false)
  const [page, setPage] = useState(0)

  usePageHeader({ breadcrumbs: [{ label: t('nav.groups') }] })

  const { data, isLoading } = useGroups({ page, size: 20 })
  const groups = data?.content ?? []

  return (
    <div>
      <HeaderActions>
        <Button leftIcon={<Plus size={14} />} size="sm" onClick={() => setDialogOpen(true)}>
          {t('groups.new')}
        </Button>
      </HeaderActions>

      {isLoading && (
        <div className="grid grid-cols-2 lg:grid-cols-3 xl:grid-cols-4 gap-4">
          {[...Array(4)].map((_, i) => (
            <div key={i} className="h-32 rounded-xl bg-slate-100 animate-pulse" />
          ))}
        </div>
      )}

      {!isLoading && groups.length === 0 && (
        <div className="flex flex-col items-center justify-center py-20 text-center">
          <div className="flex items-center justify-center size-12 rounded-full bg-slate-100 mb-4">
            <Tags size={24} className="text-slate-400" />
          </div>
          <p className="text-sm font-medium text-slate-700 mb-1">{t('groups.emptyTitle')}</p>
          <p className="text-sm text-slate-400 mb-4">{t('groups.emptySubtitle')}</p>
          <Button leftIcon={<Plus size={14} />} size="sm" onClick={() => setDialogOpen(true)}>
            {t('groups.new')}
          </Button>
        </div>
      )}

      {!isLoading && groups.length > 0 && (
        <div className="grid grid-cols-2 lg:grid-cols-3 xl:grid-cols-4 gap-4">
          {groups.map((group) => (
            <button
              key={group.id}
              onClick={() => navigate(`/groups/${group.id}`)}
              className="flex flex-col p-5 bg-white border border-slate-200 rounded-xl hover:border-slate-300 hover:shadow-sm transition-all text-left"
            >
              <div className="flex items-center justify-center size-8 rounded-lg bg-slate-100 mb-3">
                <Tags size={16} className="text-slate-600" />
              </div>

              <span className="text-sm font-semibold text-slate-900 truncate mb-1">
                {group.name}
              </span>

              {group.description && (
                <span className="text-xs text-slate-500 line-clamp-2 mb-2">
                  {group.description}
                </span>
              )}

              <div className="mt-auto pt-3 border-t border-slate-100">
                <span className="text-xs text-slate-500">
                  <span className="font-medium text-slate-700">{group.itemCount}</span>{' '}
                  {t('groups.stats.items')}
                </span>
              </div>
            </button>
          ))}
        </div>
      )}

      {data && (
        <Pagination
          page={data.page}
          totalPages={data.totalPages}
          totalElements={data.totalElements}
          onPageChange={setPage}
        />
      )}

      <CreateGroupDialog open={dialogOpen} onOpenChange={setDialogOpen} />
    </div>
  )
}
