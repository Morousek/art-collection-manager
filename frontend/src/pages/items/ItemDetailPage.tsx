import { useParams } from 'react-router'
import { useTabParam } from '../../hooks/useTabParam'
import { useTranslation } from 'react-i18next'
import { Camera, FileText, Info, Archive } from 'lucide-react'
import { Tabs } from 'radix-ui'
import { useItem } from '../../hooks/items/useItem'
import { useCollection } from '../../hooks/collections/useCollection'
import { useAttributes } from '../../hooks/collections/useAttributes'
import { usePageHeader } from '../../hooks/usePageHeader'
import { DetailHeader } from '../../components/common/DetailHeader'
import { TAB_TRIGGER_CLASS } from '../../constants/ui.constants'
import ItemInfoTab from '../../components/items/detail/ItemInfoTab'
import ItemPhotosTab from '../../components/items/detail/ItemPhotosTab'
import ItemDocumentsTab from '../../components/items/detail/ItemDocumentsTab'
import ItemLoansTab from '../../components/items/detail/ItemLoansTab'

type Tab = 'info' | 'photos' | 'documents' | 'loans'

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
    return <DetailHeader.Skeleton />
  }

  if (!item) return null

  return (
    <div>
      <DetailHeader title={item.name}>
        {item.inventoryNumber && (
          <span className="text-xs font-mono bg-slate-100 text-slate-600 px-2 py-0.5 rounded">
            {item.inventoryNumber}
          </span>
        )}
      </DetailHeader>

      <Tabs.Root value={tab} onValueChange={(v) => setTab(v as Tab)}>
        <Tabs.List className="flex gap-1 border-b border-slate-200 mb-6">
          <Tabs.Trigger value="info" className={TAB_TRIGGER_CLASS}>
            <Info size={14} />
            {t('items.tabs.info')}
          </Tabs.Trigger>
          <Tabs.Trigger value="photos" className={TAB_TRIGGER_CLASS}>
            <Camera size={14} />
            {t('items.tabs.photos')}
          </Tabs.Trigger>
          <Tabs.Trigger value="documents" className={TAB_TRIGGER_CLASS}>
            <FileText size={14} />
            {t('items.tabs.documents')}
          </Tabs.Trigger>
          <Tabs.Trigger value="loans" className={TAB_TRIGGER_CLASS}>
            <Archive size={14} />
            {t('items.tabs.loans')}
          </Tabs.Trigger>
        </Tabs.List>

        <Tabs.Content value="info" tabIndex={-1} className="outline-none">
          <ItemInfoTab item={item} attributes={attributes} rootCollectionId={collection?.rootCollectionId} />
        </Tabs.Content>
        <Tabs.Content value="photos" tabIndex={-1} className="outline-none">
          <ItemPhotosTab itemId={id!} />
        </Tabs.Content>
        <Tabs.Content value="documents" tabIndex={-1} className="outline-none">
          <ItemDocumentsTab itemId={id!} />
        </Tabs.Content>
        <Tabs.Content value="loans" tabIndex={-1} className="outline-none">
          <ItemLoansTab itemId={id!} />
        </Tabs.Content>
      </Tabs.Root>
    </div>
  )
}
