import { useState } from 'react'
import { useTranslation } from 'react-i18next'
import { Lock, Pencil, Plus, Settings2, Trash2 } from 'lucide-react'
import { Button } from '../../common/Button'
import { Skeleton } from '../../common/Skeleton'
import { AlertDialog } from '../../common/AlertDialog'
import CreateAttributeDialog from './CreateAttributeDialog'
import EditAttributeDialog from './EditAttributeDialog'
import { useAttributes } from '../../../hooks/collections/useAttributes'
import { useAttributeMutations } from '../../../hooks/collections/useAttributeMutations'
import { useApiError } from '../../../hooks/useApiError'
import { toast } from '../../../hooks/useToast'
import { ATTRIBUTE_DATA_TYPE_COLORS } from '../../../constants/ui'
import type { CollectionAttribute } from '../../../types/attributes'

interface Props {
  collectionId: string
}

export default function CollectionAttributesList({ collectionId }: Props) {
  const { t } = useTranslation()
  const { getErrorMessage } = useApiError()
  const { attributes, isLoading } = useAttributes(collectionId)
  const { remove } = useAttributeMutations(collectionId)

  const [createOpen, setCreateOpen] = useState(false)
  const [editTarget, setEditTarget] = useState<CollectionAttribute | null>(null)
  const [deleteTarget, setDeleteTarget] = useState<CollectionAttribute | null>(null)

  const systemAttrs = attributes.filter((a) => a.system)
  const customAttrs = attributes.filter((a) => !a.system)

  async function handleDelete() {
    if (!deleteTarget) return
    try {
      await remove.mutateAsync(deleteTarget.id)
      toast({ description: t('attributes.delete.successToast'), variant: 'success' })
      setDeleteTarget(null)
    } catch (err) {
      toast({ description: getErrorMessage(err, 'attributes.errors'), variant: 'error' })
    }
  }

  if (isLoading) {
    return (
      <div className="space-y-2">
        <Skeleton count={4} height="h-12" rounded="rounded-lg" />
      </div>
    )
  }

  return (
    <div className="space-y-8">
      {systemAttrs.length > 0 && (
        <section>
          <h3 className="text-xs font-semibold text-slate-400 uppercase tracking-wider mb-3">
            {t('attributes.sectionSystem')}
          </h3>
          <div className="space-y-1.5">
            {systemAttrs.map((attr) => (
              <AttributeRow
                key={attr.id}
                attr={attr}
                name={t(`attributes.system.${attr.key}`, { defaultValue: attr.name })}
                onEdit={() => setEditTarget(attr)}
                onDelete={() => setDeleteTarget(attr)}
              />
            ))}
          </div>
        </section>
      )}

      <section>
        <div className="flex items-center justify-between mb-3">
          <h3 className="text-xs font-semibold text-slate-400 uppercase tracking-wider">
            {t('attributes.sectionCustom')}
          </h3>
          <Button size="sm" variant="outline" leftIcon={<Plus size={13} />} onClick={() => setCreateOpen(true)}>
            {t('attributes.add')}
          </Button>
        </div>

        {customAttrs.length === 0 ? (
          <div className="flex flex-col items-center justify-center py-10 text-center border border-dashed border-slate-200 rounded-xl">
            <Settings2 size={22} className="text-slate-300 mb-2" />
            <p className="text-sm font-medium text-slate-500">{t('attributes.emptyCustom')}</p>
            <p className="text-xs text-slate-400 mt-1 max-w-xs">{t('attributes.emptyCustomSubtitle')}</p>
          </div>
        ) : (
          <div className="space-y-1.5">
            {customAttrs.map((attr) => (
              <AttributeRow
                key={attr.id}
                attr={attr}
                name={attr.name}
                onEdit={() => setEditTarget(attr)}
                onDelete={() => setDeleteTarget(attr)}
              />
            ))}
          </div>
        )}
      </section>

      <CreateAttributeDialog
        open={createOpen}
        onOpenChange={setCreateOpen}
        collectionId={collectionId}
      />

      {editTarget && (
        <EditAttributeDialog
          open={!!editTarget}
          onOpenChange={(open) => { if (!open) setEditTarget(null) }}
          collectionId={collectionId}
          attribute={editTarget}
        />
      )}

      <AlertDialog
        open={!!deleteTarget}
        onOpenChange={(open) => { if (!open) setDeleteTarget(null) }}
        title={t('attributes.delete.confirm')}
        description={t('attributes.delete.description')}
        onConfirm={handleDelete}
        isConfirming={remove.isPending}
        variant="destructive"
      />
    </div>
  )
}

function AttributeRow({
  attr,
  name,
  onEdit,
  onDelete,
}: {
  attr: CollectionAttribute
  name: string
  onEdit: () => void
  onDelete: () => void
}) {
  const { t } = useTranslation()

  return (
    <div className="flex items-center gap-3 px-3 py-2.5 bg-white border border-slate-200 rounded-lg group">
      <div className="flex-1 flex items-center gap-2 min-w-0">
        {attr.system && <Lock size={12} className="text-slate-300 shrink-0" />}
        <span className="text-sm font-medium text-slate-800 truncate">{name}</span>
        {attr.required && (
          <span className="text-[10px] font-medium text-slate-400 uppercase tracking-wide">
            {t('attributes.required')}
          </span>
        )}
      </div>

      <div className="flex items-center gap-2 shrink-0">
        {attr.system && (
          <span className="text-[10px] font-medium text-slate-400 uppercase tracking-wide bg-slate-50 px-1.5 py-0.5 rounded">
            {t('attributes.systemBadge')}
          </span>
        )}
        <span className={`text-[11px] font-medium px-2 py-0.5 rounded-full ${ATTRIBUTE_DATA_TYPE_COLORS[attr.dataType]}`}>
          {t(`attributes.dataTypes.${attr.dataType}`)}
        </span>
        {attr.dataType === 'SELECT' && attr.options.length > 0 && (
          <span className="text-xs text-slate-400">{attr.options.length}×</span>
        )}
        {!attr.system && (
          <div className="flex items-center gap-1 opacity-0 group-hover:opacity-100 transition-opacity">
            <button onClick={onEdit} className="p-1 text-slate-400 hover:text-slate-700 cursor-pointer rounded">
              <Pencil size={13} />
            </button>
            <button onClick={onDelete} className="p-1 text-slate-400 hover:text-red-500 cursor-pointer rounded">
              <Trash2 size={13} />
            </button>
          </div>
        )}
      </div>
    </div>
  )
}
