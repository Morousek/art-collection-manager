import { useState } from 'react'
import { useTranslation } from 'react-i18next'
import { Dialog } from 'radix-ui'
import { X, Search } from 'lucide-react'
import { Button } from '../common/Button'
import { Input } from '../common/Input'
import { useAllItems } from '../../hooks/items/useItems'
import { useGroupMutations } from '../../hooks/groups/useGroupMutations'
import { useApiError } from '../../hooks/useApiError'
import { toast } from '../../hooks/useToast'
import type { ItemListResponse } from '../../types/items'

interface Props {
  groupId: string
  open: boolean
  onOpenChange: (open: boolean) => void
}

export default function AddItemToGroupDialog({ groupId, open, onOpenChange }: Props) {
  const { t } = useTranslation()
  const { getErrorMessage } = useApiError()
  const { addItem } = useGroupMutations()
  const [search, setSearch] = useState('')
  const [addingId, setAddingId] = useState<string | null>(null)
  const [addedIds, setAddedIds] = useState<Set<string>>(new Set())

  // TODO: nahradit backend search endpointem až bude vyhledávání implementováno
  const { data } = useAllItems({ size: 100 })
  const items = (data?.content ?? []).filter(
    (item) =>
      !addedIds.has(item.id) &&
      (item.name.toLowerCase().includes(search.toLowerCase()) ||
        (item.inventoryNumber ?? '').toLowerCase().includes(search.toLowerCase())),
  )

  async function handleAdd(item: ItemListResponse) {
    setAddingId(item.id)
    try {
      await addItem.mutateAsync({ groupId, itemId: item.id })
      setAddedIds((prev) => new Set(prev).add(item.id))
      toast({ description: t('groups.addItem.successToast', { name: item.name }), variant: 'success' })
    } catch (err) {
      toast({ description: getErrorMessage(err, 'groups.errors'), variant: 'error' })
    } finally {
      setAddingId(null)
    }
  }

  return (
    <Dialog.Root open={open} onOpenChange={(o) => { if (!o) { setSearch(''); setAddedIds(new Set()) } onOpenChange(o) }}>
      <Dialog.Portal>
        <Dialog.Overlay className="fixed inset-0 bg-black/40 z-40" />
        <Dialog.Content className="fixed left-1/2 top-1/2 -translate-x-1/2 -translate-y-1/2 z-50 w-full max-w-lg bg-white rounded-2xl shadow-xl p-6 focus:outline-none">
          <div className="flex items-center justify-between mb-5">
            <Dialog.Title className="text-base font-semibold text-slate-900">
              {t('groups.addItem.title')}
            </Dialog.Title>
            <Dialog.Close className="text-slate-400 hover:text-slate-600 cursor-pointer">
              <X size={18} />
            </Dialog.Close>
          </div>

          <div className="mb-4">
            <Input
              value={search}
              onChange={(e) => setSearch(e.target.value)}
              placeholder={t('groups.addItem.searchPlaceholder')}
              leftIcon={<Search size={14} />}
              autoFocus
            />
          </div>

          <div className="max-h-72 overflow-y-auto -mx-2">
            {items.length === 0 && (
              <p className="text-sm text-slate-400 text-center py-8">{t('groups.addItem.noResults')}</p>
            )}
            {items.map((item) => (
              <div
                key={item.id}
                className="flex items-center justify-between px-3 py-2.5 rounded-lg hover:bg-slate-50"
              >
                <div className="min-w-0">
                  <p className="text-sm font-medium text-slate-900 truncate">{item.name}</p>
                  {item.inventoryNumber && (
                    <p className="text-xs text-slate-400">{item.inventoryNumber}</p>
                  )}
                </div>
                <Button
                  size="sm"
                  variant="outline"
                  isLoading={addingId === item.id}
                  onClick={() => handleAdd(item)}
                >
                  {t('groups.addItem.add')}
                </Button>
              </div>
            ))}
          </div>

          <div className="flex justify-end pt-4 border-t border-slate-100 mt-4">
            <Button variant="secondary" size="sm" onClick={() => onOpenChange(false)}>
              {t('common.close')}
            </Button>
          </div>
        </Dialog.Content>
      </Dialog.Portal>
    </Dialog.Root>
  )
}
