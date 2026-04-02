import { useMemo, useState } from 'react'
import { useTranslation } from 'react-i18next'
import { Link } from 'react-router'
import { Plus, X, Users } from 'lucide-react'
import { Button } from '../../common/Button'
import AddCreatorToItemDialog from './AddCreatorToItemDialog'
import { useItemCreatorMutations } from '../../../hooks/creators/useCreatorMutations'
import { useApiError } from '../../../hooks/useApiError'
import { toast } from '../../../hooks/useToast'
import type { ItemCreatorResponse } from '../../../types/creators'
import { CREATOR_TYPE_STYLES } from '../../../constants/creators.constants'

interface Props {
  itemId: string
  creators: ItemCreatorResponse[]
}

export default function ItemCreatorsSection({ itemId, creators }: Props) {
  const { t } = useTranslation()
  const { getErrorMessage } = useApiError()
  const [dialogOpen, setDialogOpen] = useState(false)
  const [removingId, setRemovingId] = useState<string | null>(null)

  const { remove } = useItemCreatorMutations(itemId)

  const existingCreatorIds = useMemo(
    () => new Set(creators.map((c) => c.creatorId)),
    [creators],
  )

  async function handleRemove(creatorId: string) {
    setRemovingId(creatorId)
    try {
      await remove.mutateAsync(creatorId)
      toast({ description: t('items.creators.remove.successToast'), variant: 'success' })
    } catch (err) {
      toast({ description: getErrorMessage(err, 'creators.errors'), variant: 'error' })
    } finally {
      setRemovingId(null)
    }
  }

  return (
    <section className="space-y-3">
      <div className="flex items-center justify-between">
        <h3 className="text-[10px] font-semibold text-slate-400 uppercase tracking-widest">
          {t('items.sections.creators')}
        </h3>
        <Button
          size="sm"
          variant="outline"
          leftIcon={<Plus size={12} />}
          onClick={() => setDialogOpen(true)}
        >
          {t('items.creators.add')}
        </Button>
      </div>

      <div className="border border-slate-200 rounded-xl bg-white overflow-hidden">
        {creators.length === 0 && (
          <div className="flex flex-col items-center gap-2 py-8 text-slate-400">
            <Users size={20} className="text-slate-300" />
            <p className="text-sm">{t('items.creators.noCreators')}</p>
          </div>
        )}

        {creators.length > 0 && (
          <ul className="divide-y divide-slate-100">
            {creators.map((creator) => (
              <li key={creator.creatorId} className="flex items-center justify-between px-4 py-2.5 group">
                <div className="flex items-center gap-2 min-w-0">
                  <Link
                    to={`/authors/${creator.creatorId}`}
                    className="text-sm font-medium text-slate-900 truncate hover:text-slate-600 hover:underline"
                  >
                    {creator.name}
                  </Link>
                  <span className={`inline-flex items-center px-1.5 py-0.5 rounded-full text-[10px] font-medium shrink-0 ${CREATOR_TYPE_STYLES[creator.type]}`}>
                    {t(`creators.types.${creator.type}`)}
                  </span>
                  {creator.role && (
                    <span className="text-xs text-slate-400 italic truncate">{creator.role}</span>
                  )}
                </div>
                <button
                  type="button"
                  onClick={() => handleRemove(creator.creatorId)}
                  disabled={removingId === creator.creatorId}
                  className="ml-2 p-1 rounded text-slate-300 hover:text-red-500 hover:bg-red-50 transition-colors cursor-pointer disabled:opacity-50"
                  aria-label={t('common.remove')}
                >
                  <X size={14} />
                </button>
              </li>
            ))}
          </ul>
        )}
      </div>

      <AddCreatorToItemDialog
        itemId={itemId}
        open={dialogOpen}
        onOpenChange={setDialogOpen}
        existingCreatorIds={existingCreatorIds}
      />
    </section>
  )
}
