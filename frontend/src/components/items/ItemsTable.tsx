import { useState } from 'react'
import { useNavigate } from 'react-router'
import { useTranslation } from 'react-i18next'
import { Camera, Trash2 } from 'lucide-react'
import { useItemMutations } from '../../hooks/items/useItemMutations'
import { useApiError } from '../../hooks/useApiError'
import { toast } from '../../hooks/useToast'
import { AlertDialog } from '../common/AlertDialog/AlertDialog'
import type { ItemListResponse } from '../../types/items'

interface RemoveConfig {
  onRemove: (item: ItemListResponse) => Promise<void>
  confirmTitle: (item: ItemListResponse) => string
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

export default function ItemsTable({ items, showCollection = false, isLoading = false, removeConfig }: Props) {
  const { t } = useTranslation()
  const navigate = useNavigate()
  const { getErrorMessage } = useApiError()
  const { remove } = useItemMutations()
  const [confirmItem, setConfirmItem] = useState<ItemListResponse | null>(null)
  const [isRemoving, setIsRemoving] = useState(false)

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
    <div className="border border-slate-200 rounded-xl overflow-hidden bg-white">
      <table className="w-full text-sm">
        <thead>
          <tr className="border-b border-slate-200">
            {/* Foto */}
            <th className="w-14 px-3 py-2.5" />
            {/* Název */}
            <th className="text-left px-3 py-2.5 text-[11px] font-semibold text-slate-400 uppercase tracking-wide">
              {t('items.table.name')}
            </th>
            {/* Inventární číslo */}
            <th className="text-left px-3 py-2.5 text-[11px] font-semibold text-slate-400 uppercase tracking-wide w-44">
              {t('items.table.inventoryNumber')}
            </th>
            {/* Sbírka — jen na /items */}
            {showCollection && (
              <th className="text-left px-3 py-2.5 text-[11px] font-semibold text-slate-400 uppercase tracking-wide w-48">
                {t('items.table.collection')}
              </th>
            )}
            {/* Datum */}
            <th className="text-left px-3 py-2.5 text-[11px] font-semibold text-slate-400 uppercase tracking-wide w-28">
              {t('items.table.createdAt')}
            </th>
            {/* Akce */}
            <th className="w-10" />
          </tr>
        </thead>

        <tbody className="divide-y divide-slate-100">
          {isLoading ? (
            // ── Skeleton ──────────────────────────────────────────────────────
            Array.from({ length: 5 }).map((_, i) => (
              <tr key={i}>
                <td className="px-3 py-3">
                  <div className="w-9 h-9 rounded-md bg-slate-100 animate-pulse" />
                </td>
                <td className="px-3 py-3">
                  <div
                    className="h-3.5 rounded bg-slate-100 animate-pulse"
                    style={{ width: `${60 + (i % 3) * 15}%` }}
                  />
                </td>
                <td className="px-3 py-3">
                  <div className="h-3 w-24 rounded bg-slate-100 animate-pulse" />
                </td>
                {showCollection && (
                  <td className="px-3 py-3">
                    <div className="h-3 w-32 rounded bg-slate-100 animate-pulse" />
                  </td>
                )}
                <td className="px-3 py-3">
                  <div className="h-3 w-16 rounded bg-slate-100 animate-pulse" />
                </td>
                <td />
              </tr>
            ))
          ) : items.length === 0 ? (
            // ── Prázdný stav ──────────────────────────────────────────────────
            <tr>
              <td colSpan={showCollection ? 6 : 5}>
                <div className="flex flex-col items-center justify-center py-16 gap-2">
                  <Camera size={24} strokeWidth={1.5} className="text-slate-300" />
                  <p className="text-sm text-slate-400">{t('items.empty')}</p>
                </div>
              </td>
            </tr>
          ) : (
            // ── Data ──────────────────────────────────────────────────────────
            items.map((item) => (
              <tr
                key={item.id}
                onClick={() => navigate(`/items/${item.id}`)}
                className="hover:bg-slate-50 cursor-pointer group transition-colors"
              >
                {/* Foto thumbnail */}
                <td className="px-3 py-3">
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
                </td>

                {/* Název */}
                <td className="px-3 py-3 font-medium text-slate-900">{item.name}</td>

                {/* Inventární číslo */}
                <td className="px-3 py-3">
                  {item.inventoryNumber ? (
                    <span className="font-mono text-xs text-slate-500">{item.inventoryNumber}</span>
                  ) : (
                    <span className="text-xs font-medium text-amber-600 bg-amber-50 px-1.5 py-0.5 rounded">
                      {t('items.table.missingInventoryNumber')}
                    </span>
                  )}
                </td>

                {/* Sbírka */}
                {showCollection && (
                  <td className="px-3 py-3 text-xs text-slate-400">{item.collectionName ?? '—'}</td>
                )}

                {/* Datum */}
                <td className="px-3 py-3 text-xs text-slate-400">
                  {new Date(item.createdAt).toLocaleDateString('cs-CZ')}
                </td>

                {/* Action */}
                <td className="px-3 py-3">
                  <button
                    onClick={(e) => openConfirm(item, e)}
                    className="opacity-0 group-hover:opacity-100 p-1 text-slate-400 hover:text-red-500 cursor-pointer rounded transition-opacity"
                  >
                    <Trash2 size={14} />
                  </button>
                </td>
              </tr>
            ))
          )}
        </tbody>
      </table>

      <AlertDialog
        open={!!confirmItem}
        onOpenChange={(open) => { if (!open) setConfirmItem(null) }}
        title={
          confirmItem
            ? removeConfig
              ? removeConfig.confirmTitle(confirmItem)
              : t('items.delete.confirm', { name: confirmItem.name })
            : ''
        }
        onConfirm={handleConfirm}
        isConfirming={isRemoving}
        variant="destructive"
      />
    </div>
  )
}
