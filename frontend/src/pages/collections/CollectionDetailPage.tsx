import { useState } from 'react'
import { useParams, useNavigate } from 'react-router'
import { useTabParam } from '../../hooks/useTabParam'
import { useTranslation } from 'react-i18next'
import { Plus, Layers, FolderOpen } from 'lucide-react'
import { Tabs } from 'radix-ui'
import { useCollection } from '../../hooks/collections/useCollection'
import { useSubCollections } from '../../hooks/collections/useSubCollections'
import { useCollections } from '../../hooks/collections/useCollections'
import { useItems } from '../../hooks/items/useItems'
import Pagination from '../../components/common/Pagination'
import { usePageHeader } from '../../hooks/usePageHeader'
import { Button } from '../../components/common/Button'
import CreateCollectionDialog from '../../components/collections/CreateCollectionDialog'
import CollectionAttributesList from '../../components/collections/attributes/CollectionAttributesList'
import ItemsTable from '../../components/items/ItemsTable'
import CreateItemDialog from '../../components/items/CreateItemDialog'
import { HeaderActions } from '../../components/common/HeaderActions'
import { Skeleton } from '../../components/common/Skeleton'
import { Badge } from '../../components/common/Badge'
import { DetailHeader } from '../../components/common/DetailHeader'
import { TAB_TRIGGER_CLASS } from '../../constants/ui.constants'
import type { CollectionResponse } from '../../types/collections'

const MAX_DEPTH = 5

type Tab = 'subcollections' | 'items' | 'attributes'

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
  const [tab, setTab] = useTabParam<Tab>('subcollections')
  const [itemsPage, setItemsPage] = useState(0)

  const { collection, isLoading } = useCollection(id)
  const { subCollections } = useSubCollections(id)
  const { collections } = useCollections()
  const { data: itemsData, isLoading: itemsLoading } = useItems(
    tab === 'items' ? id : undefined,
    { recursive: true, page: itemsPage, size: 20 },
  )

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
      <div>
        <DetailHeader.Skeleton />
        <div className="grid grid-cols-2 lg:grid-cols-3 gap-4">
          <Skeleton count={3} height="h-32" rounded="rounded-xl" />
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

      <DetailHeader title={collection.name}>
        <div className="flex items-center gap-2 flex-wrap">
          <Badge className="bg-slate-100 text-slate-500 uppercase tracking-wide" size="sm">
            {t(`collections.types.${collection.type}`)}
          </Badge>
          <span className="text-xs text-slate-400">
            {collection.childCount} {t('collections.stats.subcollections')}
            {' · '}
            {collection.itemCount} {t('collections.stats.items')}
          </span>
        </div>
        {collection.description && (
          <p className="mt-3 text-sm text-slate-500 max-w-xl">{collection.description}</p>
        )}
      </DetailHeader>

      <Tabs.Root value={tab} onValueChange={(v) => setTab(v as Tab)}>
        <Tabs.List className="flex gap-1 border-b border-slate-200 mb-6">
          <Tabs.Trigger value="subcollections" className={TAB_TRIGGER_CLASS}>
            {t('collections.subcollections')}
          </Tabs.Trigger>
          <Tabs.Trigger value="items" className={TAB_TRIGGER_CLASS}>
            {t('items.tab')}
          </Tabs.Trigger>
          {isRoot && (
            <Tabs.Trigger value="attributes" className={TAB_TRIGGER_CLASS}>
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
          <ItemsTable
            items={itemsData?.content ?? []}
            isLoading={itemsLoading}
          />
          {itemsData && (
            <Pagination
              page={itemsData.page}
              totalPages={itemsData.totalPages}
              totalElements={itemsData.totalElements}
              onPageChange={setItemsPage}
            />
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
