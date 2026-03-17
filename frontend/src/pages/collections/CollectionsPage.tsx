import { useState } from 'react'
import { useNavigate } from 'react-router'
import { useTranslation } from 'react-i18next'
import { Plus, Layers, FolderOpen } from 'lucide-react'
import { useCollections } from '../../hooks/collections/useCollections'
import { usePageHeader } from '../../hooks/usePageHeader'
import { Button } from '../../components/common/Button'
import { HeaderActions } from '../../components/common/HeaderActions'
import CreateCollectionDialog from '../../components/collections/CreateCollectionDialog'

export default function CollectionsPage() {
  const { t } = useTranslation()
  const navigate = useNavigate()
  const [dialogOpen, setDialogOpen] = useState(false)

  const { collections, isLoading } = useCollections()
  const rootCollections = collections.filter((c) => c.parentId === null)

  usePageHeader({})

  return (
    <div>
      <HeaderActions>
        <Button leftIcon={<Plus size={14} />} size="sm" onClick={() => setDialogOpen(true)}>
          {t('collections.new')}
        </Button>
      </HeaderActions>
      <div className="mb-6">
        <h2 className="text-xs font-semibold text-slate-400 uppercase tracking-wide">
          {t('collections.allCollections')}
        </h2>
      </div>

      {isLoading && (
        <div className="grid grid-cols-2 lg:grid-cols-3 xl:grid-cols-4 gap-4">
          {[...Array(4)].map((_, i) => (
            <div key={i} className="h-36 rounded-xl bg-slate-100 animate-pulse" />
          ))}
        </div>
      )}

      {!isLoading && rootCollections.length === 0 && (
        <div className="flex flex-col items-center justify-center py-20 text-center">
          <div className="flex items-center justify-center size-12 rounded-full bg-slate-100 mb-4">
            <FolderOpen size={24} className="text-slate-400" />
          </div>
          <p className="text-sm font-medium text-slate-700 mb-1">{t('collections.emptyTitle')}</p>
          <p className="text-sm text-slate-400 mb-4">{t('collections.emptySubtitle')}</p>
          <Button leftIcon={<Plus size={14} />} size="sm" onClick={() => setDialogOpen(true)}>
            {t('collections.new')}
          </Button>
        </div>
      )}

      {!isLoading && rootCollections.length > 0 && (
        <div className="grid grid-cols-2 lg:grid-cols-3 xl:grid-cols-4 gap-4">
          {rootCollections.map((collection) => (
            <button
              key={collection.id}
              onClick={() => navigate(`/collections/${collection.id}`)}
              className="flex flex-col p-5 bg-white border border-slate-200 rounded-xl hover:border-slate-300 hover:shadow-sm transition-all text-left group"
            >
              <div className="flex items-center justify-between mb-3">
                <div className="flex items-center justify-center size-8 rounded-lg bg-slate-100 group-hover:bg-slate-200 transition-colors shrink-0">
                  <Layers size={16} className="text-slate-600" />
                </div>
                <span className="text-[10px] font-medium text-slate-500 uppercase tracking-wide bg-slate-100 px-2 py-0.5 rounded-full">
                  {t(`collections.types.${collection.type}`)}
                </span>
              </div>

              <span className="text-sm font-semibold text-slate-900 truncate mb-1">
                {collection.name}
              </span>

              {collection.description && (
                <span className="text-xs text-slate-500 line-clamp-2 mb-2">
                  {collection.description}
                </span>
              )}

              <div className="flex items-center gap-3 mt-auto pt-3 border-t border-slate-100">
                <span className="text-xs text-slate-500">
                  <span className="font-medium text-slate-700">{collection.childCount}</span>{' '}
                  {t('collections.stats.subcollections')}
                </span>
                <span className="text-xs text-slate-500">
                  <span className="font-medium text-slate-700">{collection.itemCount}</span>{' '}
                  {t('collections.stats.items')}
                </span>
              </div>
            </button>
          ))}
        </div>
      )}

      <CreateCollectionDialog open={dialogOpen} onOpenChange={setDialogOpen} />
    </div>
  )
}
