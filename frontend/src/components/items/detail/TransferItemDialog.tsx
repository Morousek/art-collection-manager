import { useState } from 'react'
import { useTranslation } from 'react-i18next'
import { DialogShell } from '../../common/DialogShell'
import { Select } from '../../common/Select'
import { Button } from '../../common/Button'
import { useCollections } from '../../../hooks/collections/useCollections'
import { useItemMutations } from '../../../hooks/items/useItemMutations'
import { useApiError } from '../../../hooks/useApiError'
import { toast } from '../../../hooks/useToast'
import type { ItemResponse } from '../../../types/items'

interface Props {
  open: boolean
  onOpenChange: (open: boolean) => void
  item: ItemResponse
  rootCollectionId: string
}

function TransferItemForm({
  item,
  rootCollectionId,
  onClose,
}: {
  item: ItemResponse
  rootCollectionId: string
  onClose: () => void
}) {
  const { t } = useTranslation()
  const { getErrorMessage } = useApiError()
  const { collections } = useCollections()
  const { transfer } = useItemMutations()
  const [targetId, setTargetId] = useState('')
  const [isSubmitting, setIsSubmitting] = useState(false)

  const options = collections
    .filter((c) => c.rootCollectionId === rootCollectionId && c.id !== item.collectionId)
    .map((c) => ({ value: c.id, label: c.name }))

  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault()
    if (!targetId) return
    setIsSubmitting(true)
    try {
      await transfer.mutateAsync({ id: item.id, targetCollectionId: targetId })
      toast({ description: t('items.transfer.successToast'), variant: 'success' })
      onClose()
    } catch (err) {
      toast({ description: getErrorMessage(err, 'items.errors'), variant: 'error' })
    } finally {
      setIsSubmitting(false)
    }
  }

  return (
    <form onSubmit={handleSubmit} className="flex flex-col gap-4">
      <Select
        label={t('items.transfer.targetCollection')}
        options={options}
        value={targetId}
        onValueChange={setTargetId}
        placeholder={t('items.transfer.targetPlaceholder')}
      />
      <div className="flex gap-3 mt-2">
        <Button type="button" variant="secondary" size="full" onClick={onClose}>
          {t('common.cancel')}
        </Button>
        <Button type="submit" size="full" isLoading={isSubmitting} disabled={!targetId}>
          {t('items.transfer.submit')}
        </Button>
      </div>
    </form>
  )
}

export default function TransferItemDialog({ open, onOpenChange, item, rootCollectionId }: Props) {
  const { t } = useTranslation()

  return (
    <DialogShell
      open={open}
      onOpenChange={onOpenChange}
      title={t('items.transfer.title')}
    >
      {open && (
        <TransferItemForm
          item={item}
          rootCollectionId={rootCollectionId}
          onClose={() => onOpenChange(false)}
        />
      )}
    </DialogShell>
  )
}
