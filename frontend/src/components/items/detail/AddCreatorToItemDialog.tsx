import { useState } from 'react'
import { useTranslation } from 'react-i18next'
import { Dialog } from 'radix-ui'
import { X, Search } from 'lucide-react'
import { Button } from '../../common/Button'
import { Input } from '../../common/Input'
import { useCreatorSuggest } from '../../../hooks/creators/useCreators'
import { useItemCreatorMutations } from '../../../hooks/creators/useCreatorMutations'
import { useApiError } from '../../../hooks/useApiError'
import { toast } from '../../../hooks/useToast'
import { useDebounce } from '../../../hooks/useDebounce'
import { CREATOR_TYPE_STYLES } from '../../../constants/creators.constants'

interface Props {
  itemId: string
  open: boolean
  onOpenChange: (open: boolean) => void
  existingCreatorIds: Set<string>
}

export default function AddCreatorToItemDialog({ itemId, open, onOpenChange, existingCreatorIds }: Props) {
  const { t } = useTranslation()
  const { getErrorMessage } = useApiError()
  const { add } = useItemCreatorMutations(itemId)
  const [search, setSearch] = useState('')
  const [addingId, setAddingId] = useState<string | null>(null)
  const [addedIds, setAddedIds] = useState<Set<string>>(new Set())

  const debouncedSearch = useDebounce(search.trim(), 300)
  const { data: suggestions = [] } = useCreatorSuggest(debouncedSearch)

  const creators = suggestions.filter(
    (c) => !existingCreatorIds.has(c.id) && !addedIds.has(c.id),
  )

  function handleClose() {
    setSearch('')
    setAddedIds(new Set())
    onOpenChange(false)
  }

  async function handleAdd(id: string, name: string) {
    setAddingId(id)
    try {
      await add.mutateAsync({ creatorId: id })
      setAddedIds((prev) => new Set(prev).add(id))
      toast({ description: t('items.creators.addDialog.successToast', { name }), variant: 'success' })
    } catch (err) {
      toast({ description: getErrorMessage(err, 'creators.errors'), variant: 'error' })
    } finally {
      setAddingId(null)
    }
  }

  return (
    <Dialog.Root open={open} onOpenChange={(o) => (o ? onOpenChange(true) : handleClose())}>
      <Dialog.Portal>
        <Dialog.Overlay className="fixed inset-0 bg-black/40 z-40" />
        <Dialog.Content className="fixed left-1/2 top-1/2 -translate-x-1/2 -translate-y-1/2 z-50 w-full max-w-lg bg-white rounded-2xl shadow-xl p-6 focus:outline-none">
          <div className="flex items-center justify-between mb-5">
            <Dialog.Title className="text-base font-semibold text-slate-900">
              {t('items.creators.addDialog.title')}
            </Dialog.Title>
            <Dialog.Close className="text-slate-400 hover:text-slate-600 cursor-pointer">
              <X size={18} />
            </Dialog.Close>
          </div>

          <div className="mb-4">
            <Input
              value={search}
              onChange={(e) => setSearch(e.target.value)}
              placeholder={t('items.creators.addDialog.searchPlaceholder')}
              leftIcon={<Search size={14} />}
              autoFocus
            />
          </div>

          <div className="max-h-72 overflow-y-auto -mx-2">
            {debouncedSearch.length < 2 && (
              <p className="text-sm text-slate-400 text-center py-8">
                {t('items.creators.addDialog.typeToSearch')}
              </p>
            )}
            {debouncedSearch.length >= 2 && creators.length === 0 && (
              <p className="text-sm text-slate-400 text-center py-8">
                {t('items.creators.addDialog.noResults')}
              </p>
            )}
            {creators.map((creator) => (
              <div
                key={creator.id}
                className="flex items-center justify-between px-3 py-2.5 rounded-lg hover:bg-slate-50"
              >
                <div className="flex items-center gap-2 min-w-0">
                  <p className="text-sm font-medium text-slate-900 truncate">{creator.name}</p>
                  <span className={`inline-flex items-center px-1.5 py-0.5 rounded-full text-[10px] font-medium shrink-0 ${CREATOR_TYPE_STYLES[creator.type]}`}>
                    {t(`creators.types.${creator.type}`)}
                  </span>
                </div>
                <Button
                  size="sm"
                  variant="outline"
                  isLoading={addingId === creator.id}
                  onClick={() => handleAdd(creator.id, creator.name)}
                >
                  {t('items.creators.addDialog.add')}
                </Button>
              </div>
            ))}
          </div>

          <div className="flex justify-end pt-4 border-t border-slate-100 mt-4">
            <Button variant="secondary" size="sm" onClick={handleClose}>
              {t('common.close')}
            </Button>
          </div>
        </Dialog.Content>
      </Dialog.Portal>
    </Dialog.Root>
  )
}
