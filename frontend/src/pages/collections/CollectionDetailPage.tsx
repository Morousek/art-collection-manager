import { useState } from 'react'
import { useParams, useNavigate } from 'react-router'
import { useTranslation } from 'react-i18next'
import { Plus, Layers, FolderOpen } from 'lucide-react'
import { useCollection } from '../../hooks/collections/useCollection'
import { useSubCollections } from '../../hooks/collections/useSubCollections'
import { useCollections } from '../../hooks/collections/useCollections'
import { usePageHeader } from '../../hooks/usePageHeader'
import { Button } from '../../components/common/Button'
import CreateCollectionDialog from '../../components/collections/CreateCollectionDialog'
import CollectionAttributesList from '../../components/collections/attributes/CollectionAttributesList'
import type { CollectionResponse } from '../../types/collections'

const MAX_DEPTH = 5

type Tab = 'subcollections' | 'attributes'

function getDepth(id: string, collections: CollectionResponse[]): number {
  let depth = 0
  let current = collections.find((c) => c.id === id)
  while (current?.parentId) {
    depth++
    current = collections.find((c) => c.id === current!.parentId)
  }
  return depth
}

export default function CollectionDetailPage() {
  const { id } = useParams<{ id: string }>()
  const { t } = useTranslation()
  const navigate = useNavigate()
  const [dialogOpen, setDialogOpen] = useState(false)
  const [tab, setTab] = useState<Tab>('subcollections')

  const { collection, isLoading } = useCollection(id)
  const { subCollections } = useSubCollections(id)
  const { collections } = useCollections()

  const depth = id ? getDepth(id, collections) : 0
  const canAddSubcollection = depth < MAX_DEPTH - 1
  const isRoot = !collection?.parentId

  usePageHeader({
    breadcrumbs: collection
      ? [
          { label: t('nav.collections'), to: '/collections' },
          ...(collection.parentId && collection.parentName
            ? [{ label: collection.parentName, to: `/collections/${collection.parentId}` }]
            : []),
          { label: collection.name },
        ]
      : undefined,
    actions:
      tab === 'subcollections' && canAddSubcollection ? (
        <Button leftIcon={<Plus size={14} />} size="sm" onClick={() => setDialogOpen(true)}>
          {t('collections.addSubcollection')}
        </Button>
      ) : undefined,
  })

  if (isLoading) {
    return (
      <div className="space-y-4">
        <div className="h-8 w-56 rounded-lg bg-slate-100 animate-pulse" />
        <div className="grid grid-cols-2 lg:grid-cols-3 gap-4 mt-6">
          {[...Array(3)].map((_, i) => (
            <div key={i} className="h-32 rounded-xl bg-slate-100 animate-pulse" />
          ))}
        </div>
      </div>
    )
  }

  if (!collection) return null

  return (
    <div>
      {/* Header */}
      <div className="mb-6">
        <h1 className="text-xl font-bold text-slate-900 mb-2">{collection.name}</h1>
        <div className="flex items-center gap-2 flex-wrap">
          <span className="text-[10px] font-medium text-slate-500 uppercase tracking-wide bg-slate-100 px-2 py-0.5 rounded-full">
            {t(`collections.types.${collection.type}`)}
          </span>
          <span className="text-xs text-slate-400">
            {collection.childCount} {t('collections.stats.subcollections')}
            {' · '}
            {collection.itemCount} {t('collections.stats.items')}
          </span>
        </div>
        {collection.description && (
          <p className="mt-3 text-sm text-slate-500 max-w-xl">{collection.description}</p>
        )}
      </div>

      {/* Tabs */}
      <div className="flex gap-1 border-b border-slate-200 mb-6">
        <TabButton active={tab === 'subcollections'} onClick={() => setTab('subcollections')}>
          {t('collections.subcollections')}
        </TabButton>
        {isRoot && (
          <TabButton active={tab === 'attributes'} onClick={() => setTab('attributes')}>
            {t('attributes.tab')}
          </TabButton>
        )}
      </div>

      {/* Tab content */}
      {tab === 'subcollections' && (
        <>
          {subCollections.length === 0 ? (
            <div className="flex flex-col items-center justify-center py-12 text-center border border-dashed border-slate-200 rounded-xl">
              <FolderOpen size={24} className="text-slate-300 mb-2" />
              <p className="text-sm text-slate-400">
                {canAddSubcollection
                  ? t('collections.emptySubcollections')
                  : t('collections.maxDepthReached')}
              </p>
            </div>
          ) : (
            <div className="grid grid-cols-2 lg:grid-cols-3 xl:grid-cols-4 gap-4">
              {subCollections.map((sub) => (
                <button
                  key={sub.id}
                  onClick={() => navigate(`/collections/${sub.id}`)}
                  className="flex flex-col p-4 bg-white border border-slate-200 rounded-xl hover:border-slate-300 hover:shadow-sm transition-all text-left group cursor-pointer"
                >
                  <div className="flex items-center justify-center size-8 rounded-lg bg-slate-100 group-hover:bg-slate-200 transition-colors mb-3">
                    <Layers size={16} className="text-slate-600" />
                  </div>
                  <span className="text-sm font-semibold text-slate-900 truncate mb-1">
                    {sub.name}
                  </span>
                  <span className="text-xs text-slate-500">
                    {sub.itemCount} {t('collections.stats.items')}
                  </span>
                </button>
              ))}
            </div>
          )}
        </>
      )}

      {tab === 'attributes' && id && (
        <CollectionAttributesList collectionId={id} />
      )}

      {canAddSubcollection && (
        <CreateCollectionDialog
          open={dialogOpen}
          onOpenChange={setDialogOpen}
          parentId={id}
          parentType={collection.type}
        />
      )}
    </div>
  )
}

function TabButton({
  children,
  active,
  onClick,
}: {
  children: React.ReactNode
  active: boolean
  onClick: () => void
}) {
  return (
    <button
      onClick={onClick}
      className={`px-4 py-2 text-sm font-medium border-b-2 -mb-px transition-colors cursor-pointer ${
        active
          ? 'border-slate-900 text-slate-900'
          : 'border-transparent text-slate-500 hover:text-slate-700'
      }`}
    >
      {children}
    </button>
  )
}
