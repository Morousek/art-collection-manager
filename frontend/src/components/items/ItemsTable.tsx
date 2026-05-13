import { useState } from 'react'
import { Link, useNavigate } from 'react-router'
import { useTranslation } from 'react-i18next'
import { Camera, Trash2 } from 'lucide-react'
import { Table } from '../common/Table'
import { AlertDialog } from '../common/AlertDialog'
import { useItemMutations } from '../../hooks/items/useItemMutations'
import { useApiError } from '../../hooks/useApiError'
import { toast } from '../../hooks/useToast'
import type { ItemListResponse } from '../../types/items'

interface RemoveConfig {
  onRemove: (item: ItemListResponse) => Promise<void>
  confirmTitle: (item: ItemListResponse) => string
  confirmDescription: (item: ItemListResponse) => string
  successToast: (item: ItemListResponse) => string
}

interface Props {
  items: ItemListResponse[]
  /**
   * When true, shows a Sbírka column — used on the global /items page.
   * When false (default), hides it — used inside CollectionDetailPage.
   */
  showCollection?: boolean
  isLoading?: boolean
  /** When provided, replaces the default delete-item action (e.g. remove from group). */
  removeConfig?: RemoveConfig
}

const SKELETON_COLS_WITH_COLLECTION = [
  { type: 'square' as const },
  { type: 'text' as const },
  { type: 'text' as const },
  { type: 'text' as const },
  { type: 'text' as const },
  { type: 'text' as const },
  { type: 'action' as const },
]

const SKELETON_COLS_WITHOUT_COLLECTION = [
  { type: 'square' as const },
  { type: 'text' as const },
  { type: 'text' as const },
  { type: 'text' as const },
  { type: 'text' as const },
  { type: 'action' as const },
]

export default function ItemsTable({ items, showCollection = false, isLoading = false, removeConfig }: Props) {
  const { t } = useTranslation()
  const navigate = useNavigate()
  const { getErrorMessage } = useApiError()
  const { remove } = useItemMutations()
  const [confirmItem, setConfirmItem] = useState<ItemListResponse | null>(null)
  const [isRemoving, setIsRemoving] = useState(false)

  const colSpan = showCollection ? 7 : 6

  function openConfirm(item: ItemListResponse, e: React.MouseEvent) {
    e.stopPropagation()
    setConfirmItem(item)
  }

  async function handleConfirm() {
    if (!confirmItem) return
    setIsRemoving(true)
    try {
      if (removeConfig) {
        await removeConfig.onRemove(confirmItem)
        toast({ description: removeConfig.successToast(confirmItem), variant: 'success' })
      } else {
        await remove.mutateAsync(confirmItem.id)
        toast({ description: t('items.delete.successToast'), variant: 'success' })
      }
      setConfirmItem(null)
    } catch (err) {
      toast({ description: getErrorMessage(err, 'items.errors'), variant: 'error' })
    } finally {
      setIsRemoving(false)
    }
  }

  return (
    <>
      <Table>
        <Table.Header>
          <Table.HeaderCell className="w-14 px-3" />
          <Table.HeaderCell>{t('items.table.name')}</Table.HeaderCell>
          <Table.HeaderCell className="w-44">{t('items.table.inventoryNumber')}</Table.HeaderCell>
          {showCollection && (
            <Table.HeaderCell className="w-48">{t('items.table.collection')}</Table.HeaderCell>
          )}
          <Table.HeaderCell className="w-48">{t('items.table.creators')}</Table.HeaderCell>
          <Table.HeaderCell className="w-28">{t('items.table.createdAt')}</Table.HeaderCell>
          <Table.HeaderCell className="w-10" />
        </Table.Header>

        <Table.Body>
          {isLoading ? (
            <Table.Skeleton
              rows={5}
              cols={showCollection ? SKELETON_COLS_WITH_COLLECTION : SKELETON_COLS_WITHOUT_COLLECTION}
            />
          ) : items.length === 0 ? (
            <Table.Empty
              icon={<Camera size={24} strokeWidth={1.5} />}
              text={t('items.empty')}
              colSpan={colSpan}
            />
          ) : (
            items.map((item) => (
              <Table.Row key={item.id} onClick={() => navigate(`/items/${item.id}`)}>
                <Table.Cell className="w-14 px-3">
                  {item.mainPhoto ? (
                    <img
                      src={item.mainPhoto.variants['thumb'] ?? item.mainPhoto.variants['original']}
                      alt=""
                      className="w-9 h-9 rounded-md object-cover"
                    />
                  ) : (
                    <div className="w-9 h-9 rounded-md bg-slate-100 flex items-center justify-center">
                      <Camera size={14} className="text-slate-300" />
                    </div>
                  )}
                </Table.Cell>

                <Table.Cell className="font-medium text-slate-900">{item.name}</Table.Cell>

                <Table.Cell>
                  {item.inventoryNumber ? (
                    <span className="font-mono text-xs text-slate-500">{item.inventoryNumber}</span>
                  ) : (
                    <span className="text-xs font-medium text-amber-600 bg-amber-50 px-1.5 py-0.5 rounded">
                      {t('items.table.missingInventoryNumber')}
                    </span>
                  )}
                </Table.Cell>

                {showCollection && (
                  <Table.Cell className="text-xs text-slate-400">{item.collectionName ?? '—'}</Table.Cell>
                )}

                <Table.Cell>
                  {item.creators.length === 0 ? (
                    <span className="text-xs text-slate-300">—</span>
                  ) : (
                    <div className="flex flex-wrap gap-x-1 gap-y-0.5">
                      {item.creators.map((creator, i) => (
                        <span key={creator.id} className="text-xs text-slate-500">
                          <Link
                            to={`/authors/${creator.id}`}
                            onClick={(e) => e.stopPropagation()}
                            className="hover:text-slate-900 hover:underline"
                          >
                            {creator.name}
                          </Link>
                          {i < item.creators.length - 1 && ','}
                        </span>
                      ))}
                    </div>
                  )}
                </Table.Cell>

                <Table.Cell className="text-xs text-slate-400">
                  {new Date(item.createdAt).toLocaleDateString('cs-CZ')}
                </Table.Cell>

                <Table.Cell>
                  <button
                    onClick={(e) => openConfirm(item, e)}
                    className="opacity-0 group-hover:opacity-100 p-1 text-slate-400 hover:text-red-500 cursor-pointer rounded transition-opacity"
                  >
                    <Trash2 size={14} />
                  </button>
                </Table.Cell>
              </Table.Row>
            ))
          )}
        </Table.Body>
      </Table>

      <AlertDialog
        open={!!confirmItem}
        onOpenChange={(open) => { if (!open) setConfirmItem(null) }}
        title={
          confirmItem
            ? removeConfig
              ? removeConfig.confirmTitle(confirmItem)
              : t('items.delete.confirm')
            : ''
        }
        description={
          confirmItem
            ? removeConfig
              ? removeConfig.confirmDescription(confirmItem)
              : t('items.delete.description', { name: confirmItem.name })
            : ''
        }
        onConfirm={handleConfirm}
        isConfirming={isRemoving}
        variant="destructive"
      />
    </>
  )
}
