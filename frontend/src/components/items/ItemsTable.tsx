import { useTranslation } from 'react-i18next'
import { useNavigate } from 'react-router'
import { Trash2 } from 'lucide-react'
import { useItemMutations } from '../../hooks/items/useItemMutations'
import { useApiError } from '../../hooks/useApiError'
import { toast } from '../../hooks/useToast'
import type { ItemListResponse } from '../../types/items'

interface Props {
  items: ItemListResponse[]
  collectionId: string
}

export default function ItemsTable({ items, collectionId }: Props) {
  const { t } = useTranslation()
  const navigate = useNavigate()
  const { getErrorMessage } = useApiError()
  const { remove } = useItemMutations(collectionId)

  async function handleDelete(item: ItemListResponse, e: React.MouseEvent) {
    e.stopPropagation()
    if (!window.confirm(t('items.delete.confirm', { name: item.name }))) return
    try {
      await remove.mutateAsync(item.id)
      toast({ description: t('items.delete.successToast'), variant: 'success' })
    } catch (err) {
      toast({ description: getErrorMessage(err, 'items.errors'), variant: 'error' })
    }
  }

  return (
    <div className="border border-slate-200 rounded-xl overflow-hidden">
      <table className="w-full text-sm">
        <thead>
          <tr className="border-b border-slate-200 bg-slate-50">
            <th className="text-left px-4 py-2.5 text-xs font-semibold text-slate-500 uppercase tracking-wide">
              {t('items.table.name')}
            </th>
            <th className="text-left px-4 py-2.5 text-xs font-semibold text-slate-500 uppercase tracking-wide">
              {t('items.table.inventoryNumber')}
            </th>
            <th className="text-left px-4 py-2.5 text-xs font-semibold text-slate-500 uppercase tracking-wide">
              {t('items.table.createdAt')}
            </th>
            <th className="w-12" />
          </tr>
        </thead>
        <tbody className="divide-y divide-slate-100">
          {items.map((item) => (
            <tr
              key={item.id}
              onClick={() => navigate(`/items/${item.id}`)}
              className="hover:bg-slate-50 cursor-pointer group transition-colors"
            >
              <td className="px-4 py-3 font-medium text-slate-900">{item.name}</td>
              <td className="px-4 py-3 text-slate-500 font-mono text-xs">
                {item.inventoryNumber ?? <span className="text-slate-300 font-sans">—</span>}
              </td>
              <td className="px-4 py-3 text-slate-400">
                {new Date(item.createdAt).toLocaleDateString('cs-CZ')}
              </td>
              <td className="px-4 py-3">
                <button
                  onClick={(e) => handleDelete(item, e)}
                  className="opacity-0 group-hover:opacity-100 p-1 text-slate-400 hover:text-red-500 cursor-pointer rounded transition-opacity"
                >
                  <Trash2 size={14} />
                </button>
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  )
}
