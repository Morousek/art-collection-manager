import { useParams } from 'react-router'
import { useTabParam } from '../../hooks/useTabParam'
import { useTranslation } from 'react-i18next'
import { Camera, FileText, Info, Archive } from 'lucide-react'
import { Tabs } from 'radix-ui'
import { useItem } from '../../hooks/items/useItem'
import { useCollection } from '../../hooks/collections/useCollection'
import { useAttributes } from '../../hooks/collections/useAttributes'
import { usePageHeader } from '../../hooks/usePageHeader'
import ItemInfoTab from '../../components/items/detail/ItemInfoTab'
import ItemPhotosTab from '../../components/items/detail/ItemPhotosTab'
import ItemDocumentsTab from '../../components/items/detail/ItemDocumentsTab'
import ItemLoansTab from '../../components/items/detail/ItemLoansTab'

type Tab = 'info' | 'photos' | 'documents' | 'loans'

const triggerClass =
  'flex items-center gap-1.5 px-4 py-2 text-sm font-medium border-b-2 -mb-px transition-colors cursor-pointer outline-none ' +
  'data-[state=active]:border-slate-900 data-[state=active]:text-slate-900 ' +
  'data-[state=inactive]:border-transparent data-[state=inactive]:text-slate-500 data-[state=inactive]:hover:text-slate-700'

export default function ItemDetailPage() {
  const { id } = useParams<{ id: string }>()
  const { t } = useTranslation()
  const [tab, setTab] = useTabParam<Tab>('info')

  const { item, isLoading } = useItem(id)
  const { collection } = useCollection(item?.collectionId)
  const { attributes } = useAttributes(item?.collectionId)

  usePageHeader({
    breadcrumbs:
      item && collection
        ? [
            { label: t('nav.collections'), to: '/collections' },
            { label: collection.name, to: `/collections/${collection.id}` },
            { label: item.name },
          ]
        : undefined,
  })

  if (isLoading) {
    return (
      <div className="space-y-4">
        <div className="h-8 w-56 rounded-lg bg-slate-100 animate-pulse" />
        <div className="h-4 w-32 rounded bg-slate-100 animate-pulse" />
      </div>
    )
  }

  if (!item) return null

  return (
    <div>
      {/* Header */}
      <div className="mb-6">
        <h1 className="text-xl font-bold text-slate-900 mb-2">{item.name}</h1>
        {item.inventoryNumber && (
          <span className="text-xs font-mono bg-slate-100 text-slate-600 px-2 py-0.5 rounded">
            {item.inventoryNumber}
          </span>
        )}
      </div>

      <Tabs.Root value={tab} onValueChange={(v) => setTab(v as Tab)}>
        <Tabs.List className="flex gap-1 border-b border-slate-200 mb-6">
          <Tabs.Trigger value="info" className={triggerClass}>
            <Info size={14} />
            {t('items.tabs.info')}
          </Tabs.Trigger>
          <Tabs.Trigger value="photos" className={triggerClass}>
            <Camera size={14} />
            {t('items.tabs.photos')}
          </Tabs.Trigger>
          <Tabs.Trigger value="documents" className={triggerClass}>
            <FileText size={14} />
            {t('items.tabs.documents')}
          </Tabs.Trigger>
          <Tabs.Trigger value="loans" className={triggerClass}>
            <Archive size={14} />
            {t('items.tabs.loans')}
          </Tabs.Trigger>
        </Tabs.List>

        <Tabs.Content value="info" tabIndex={-1}>
          <ItemInfoTab item={item} attributes={attributes} />
        </Tabs.Content>
        <Tabs.Content value="photos" tabIndex={-1}>
          <ItemPhotosTab itemId={id!} />
        </Tabs.Content>
        <Tabs.Content value="documents" tabIndex={-1}>
          <ItemDocumentsTab itemId={id!} />
        </Tabs.Content>
        <Tabs.Content value="loans" tabIndex={-1}>
          <ItemLoansTab itemId={id!} />
        </Tabs.Content>
      </Tabs.Root>
    </div>
  )
}
