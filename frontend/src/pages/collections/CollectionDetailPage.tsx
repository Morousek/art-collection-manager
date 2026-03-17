import { useState } from 'react'
import { useParams, useNavigate } from 'react-router'
import { useTranslation } from 'react-i18next'
import { Plus, Layers, FolderOpen, Package } from 'lucide-react'
import { Tabs } from 'radix-ui'
import { useCollection } from '../../hooks/collections/useCollection'
import { useSubCollections } from '../../hooks/collections/useSubCollections'
import { useCollections } from '../../hooks/collections/useCollections'
import { useItems } from '../../hooks/items/useItems'
import { usePageHeader } from '../../hooks/usePageHeader'
import { Button } from '../../components/common/Button'
import CreateCollectionDialog from '../../components/collections/CreateCollectionDialog'
import CollectionAttributesList from '../../components/collections/attributes/CollectionAttributesList'
import ItemsTable from '../../components/items/ItemsTable'
import CreateItemDialog from '../../components/items/CreateItemDialog'
import { HeaderActions } from '../../components/common/HeaderActions'
import type { CollectionResponse } from '../../types/collections'

const MAX_DEPTH = 5

type Tab = 'subcollections' | 'items' | 'attributes'

const triggerClass =
  'px-4 py-2 text-sm font-medium border-b-2 -mb-px transition-colors cursor-pointer outline-none ' +
  'data-[state=active]:border-slate-900 data-[state=active]:text-slate-900 ' +
  'data-[state=inactive]:border-transparent data-[state=inactive]:text-slate-500 data-[state=inactive]:hover:text-slate-700'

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
  const [collectionDialogOpen, setCollectionDialogOpen] = useState(false)
  const [itemDialogOpen, setItemDialogOpen] = useState(false)
  const [tab, setTab] = useState<Tab>('subcollections')

  const { collection, isLoading } = useCollection(id)
  const { subCollections } = useSubCollections(id)
  const { collections } = useCollections()
  const { items, isLoading: itemsLoading } = useItems(tab === 'items' ? id : undefined, true)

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
      {tab === 'subcollections' && canAddSubcollection && (
        <HeaderActions>
          <Button leftIcon={<Plus size={14} />} size="sm" onClick={() => setCollectionDialogOpen(true)}>
            {t('collections.addSubcollection')}
          </Button>
        </HeaderActions>
      )}
      {tab === 'items' && (
        <HeaderActions>
          <Button leftIcon={<Plus size={14} />} size="sm" onClick={() => setItemDialogOpen(true)}>
            {t('items.add')}
          </Button>
        </HeaderActions>
      )}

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

      <Tabs.Root value={tab} onValueChange={(v) => setTab(v as Tab)}>
        <Tabs.List className="flex gap-1 border-b border-slate-200 mb-6">
          <Tabs.Trigger value="subcollections" className={triggerClass}>
            {t('collections.subcollections')}
          </Tabs.Trigger>
          <Tabs.Trigger value="items" className={triggerClass}>
            {t('items.tab')}
          </Tabs.Trigger>
          {isRoot && (
            <Tabs.Trigger value="attributes" className={triggerClass}>
              {t('attributes.tab')}
            </Tabs.Trigger>
          )}
        </Tabs.List>

        <Tabs.Content value="subcollections" tabIndex={-1}>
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
        </Tabs.Content>

        <Tabs.Content value="items" tabIndex={-1}>
          {itemsLoading ? (
            <div className="space-y-2">
              {[...Array(3)].map((_, i) => (
                <div key={i} className="h-12 rounded-lg bg-slate-100 animate-pulse" />
              ))}
            </div>
          ) : items.length === 0 ? (
            <div className="flex flex-col items-center justify-center py-12 text-center border border-dashed border-slate-200 rounded-xl">
              <Package size={24} className="text-slate-300 mb-2" />
              <p className="text-sm text-slate-400">{t('items.empty')}</p>
            </div>
          ) : (
            <ItemsTable items={items} collectionId={id!} />
          )}
        </Tabs.Content>

        {isRoot && id && (
          <Tabs.Content value="attributes" tabIndex={-1}>
            <CollectionAttributesList collectionId={id} />
          </Tabs.Content>
        )}
      </Tabs.Root>

      {canAddSubcollection && (
        <CreateCollectionDialog
          open={collectionDialogOpen}
          onOpenChange={setCollectionDialogOpen}
          parentId={id}
          parentType={collection.type}
        />
      )}

      <CreateItemDialog
        open={itemDialogOpen}
        onOpenChange={setItemDialogOpen}
        collectionId={id}
        collectionName={collection.name}
      />
    </div>
  )
}
