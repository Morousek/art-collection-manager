import { useMemo } from 'react'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { useTranslation } from 'react-i18next'
import { Button } from '../common/Button'
import { Input } from '../common/Input'
import { Textarea } from '../common/Textarea'
import { DialogShell } from '../common/DialogShell'
import { useGroupMutations } from '../../hooks/groups/useGroupMutations'
import { useApiError } from '../../hooks/useApiError'
import { toast } from '../../hooks/useToast'
import { groupSchema, type GroupFormValues } from '../../schemas/groups.schemas'
import type { GroupResponse } from '../../types/groups'

interface Props {
  open: boolean
  onOpenChange: (open: boolean) => void
  group: GroupResponse
}

function EditGroupForm({ group, onClose }: { group: GroupResponse; onClose: () => void }) {
  const { t } = useTranslation()
  const { getErrorMessage } = useApiError()
  const { update } = useGroupMutations()
  const schema = useMemo(() => groupSchema(t), [t])

  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting, isDirty },
  } = useForm<GroupFormValues>({
    resolver: zodResolver(schema),
    defaultValues: {
      name: group.name,
      description: group.description ?? '',
    },
  })

  async function onSubmit(values: GroupFormValues) {
    try {
      await update.mutateAsync({
        id: group.id,
        data: {
          name: values.name,
          description: values.description || null,
        },
      })
      toast({ description: t('groups.edit.successToast'), variant: 'success' })
      onClose()
    } catch (err) {
      toast({ description: getErrorMessage(err, 'groups.errors'), variant: 'error' })
    }
  }

  return (
    <form onSubmit={handleSubmit(onSubmit)} className="space-y-4" noValidate>
      <Input
        label={t('groups.fields.name')}
        placeholder={t('groups.fields.namePlaceholder')}
        variant={errors.name ? 'error' : 'default'}
        helperText={errors.name?.message}
        autoFocus
        {...register('name')}
      />

      <Textarea
        label={t('groups.fields.description')}
        placeholder={t('groups.fields.descriptionPlaceholder')}
        rows={3}
        {...register('description')}
      />

      <div className="flex gap-3 pt-2">
        <Button type="button" variant="secondary" size="full" onClick={onClose}>
          {t('common.cancel')}
        </Button>
        <Button type="submit" size="full" isLoading={isSubmitting} disabled={!isDirty}>
          {isSubmitting ? t('groups.edit.submitting') : t('groups.edit.submit')}
        </Button>
      </div>
    </form>
  )
}

export default function EditGroupDialog({ open, onOpenChange, group }: Props) {
  const { t } = useTranslation()

  return (
    <DialogShell open={open} onOpenChange={onOpenChange} title={t('groups.edit.title')}>
      {open && <EditGroupForm group={group} onClose={() => onOpenChange(false)} />}
    </DialogShell>
  )
}
