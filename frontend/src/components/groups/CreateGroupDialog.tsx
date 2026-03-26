import { useEffect, useMemo } from 'react'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { useTranslation } from 'react-i18next'
import { Dialog } from 'radix-ui'
import { X } from 'lucide-react'
import { Button } from '../common/Button'
import { Input } from '../common/Input'
import { Textarea } from '../common/Textarea'
import { useGroupMutations } from '../../hooks/groups/useGroupMutations'
import { useApiError } from '../../hooks/useApiError'
import { toast } from '../../hooks/useToast'
import { groupSchema, type GroupFormValues } from '../../schemas/groups.schemas'

interface Props {
  open: boolean
  onOpenChange: (open: boolean) => void
}

export default function CreateGroupDialog({ open, onOpenChange }: Props) {
  const { t } = useTranslation()
  const { getErrorMessage } = useApiError()
  const { create } = useGroupMutations()
  const schema = useMemo(() => groupSchema(t), [t])

  const {
    register,
    handleSubmit,
    reset,
    formState: { errors, isSubmitting },
  } = useForm<GroupFormValues>({
    resolver: zodResolver(schema),
    defaultValues: { name: '', description: '' },
  })

  useEffect(() => {
    if (open) reset({ name: '', description: '' })
  }, [open, reset])

  async function onSubmit(values: GroupFormValues) {
    try {
      await create.mutateAsync({ name: values.name, description: values.description || null })
      toast({ description: t('groups.create.successToast'), variant: 'success' })
      onOpenChange(false)
    } catch (err) {
      toast({ description: getErrorMessage(err, 'groups.errors'), variant: 'error' })
    }
  }

  return (
    <Dialog.Root open={open} onOpenChange={onOpenChange}>
      <Dialog.Portal>
        <Dialog.Overlay className="fixed inset-0 bg-black/40 z-40" />
        <Dialog.Content className="fixed left-1/2 top-1/2 -translate-x-1/2 -translate-y-1/2 z-50 w-full max-w-md bg-white rounded-2xl shadow-xl p-6 focus:outline-none">
          <div className="flex items-center justify-between mb-5">
            <Dialog.Title className="text-base font-semibold text-slate-900">
              {t('groups.create.title')}
            </Dialog.Title>
            <Dialog.Close className="text-slate-400 hover:text-slate-600 cursor-pointer">
              <X size={18} />
            </Dialog.Close>
          </div>

          <form onSubmit={handleSubmit(onSubmit)} className="space-y-4" noValidate>
            <Input
              label={t('groups.fields.name')}
              placeholder={t('groups.fields.namePlaceholder')}
              variant={errors.name ? 'error' : 'default'}
              helperText={errors.name?.message}
              {...register('name')}
            />

            <Textarea
              label={t('groups.fields.description')}
              placeholder={t('groups.fields.descriptionPlaceholder')}
              rows={3}
              {...register('description')}
            />

            <div className="flex gap-3 pt-2">
              <Button type="button" variant="secondary" size="full" onClick={() => onOpenChange(false)}>
                {t('common.cancel')}
              </Button>
              <Button type="submit" size="full" isLoading={isSubmitting}>
                {isSubmitting ? t('groups.create.submitting') : t('groups.create.submit')}
              </Button>
            </div>
          </form>
        </Dialog.Content>
      </Dialog.Portal>
    </Dialog.Root>
  )
}
