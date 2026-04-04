import { useEffect } from 'react'
import { useForm, Controller } from 'react-hook-form'
import { useTranslation } from 'react-i18next'
import { Dialog } from 'radix-ui'
import { X } from 'lucide-react'
import { useMutation, useQueryClient } from '@tanstack/react-query'
import { Button } from '../common/Button'
import { Input } from '../common/Input'
import { Select } from '../common/Select'
import { useApiError } from '../../hooks/useApiError'
import { toast } from '../../hooks/useToast'
import { membersApi } from '../../api/members.api'
import { QUERY_KEYS } from '../../constants/queryKeys'
import type { InviteRequest } from '../../types/members'
import type { Role } from '../../types/auth'

interface Props {
  open: boolean
  onOpenChange: (open: boolean) => void
}

export default function InviteMemberDialog({ open, onOpenChange }: Props) {
  const { t } = useTranslation()
  const { getErrorMessage } = useApiError()
  const queryClient = useQueryClient()

  const { register, handleSubmit, reset, control, formState: { errors, isSubmitting } } =
    useForm<InviteRequest>({ defaultValues: { email: '', role: 'EMPLOYEE' } })

  useEffect(() => {
    if (open) reset({ email: '', role: 'EMPLOYEE' })
  }, [open, reset])

  const invite = useMutation({
    mutationFn: membersApi.invite,
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: QUERY_KEYS.members.all })
      toast({ description: t('settings.members.inviteDialog.successToast'), variant: 'success' })
      onOpenChange(false)
    },
    onError: (err) => {
      toast({ description: getErrorMessage(err, 'settings.members.errors'), variant: 'error' })
    },
  })

  const roleOptions: { value: Role; label: string }[] = [
    { value: 'ADMIN',    label: t('roles.ADMIN') },
    { value: 'EMPLOYEE', label: t('roles.EMPLOYEE') },
  ]

  return (
    <Dialog.Root open={open} onOpenChange={onOpenChange}>
      <Dialog.Portal>
        <Dialog.Overlay className="fixed inset-0 bg-black/40 z-40" />
        <Dialog.Content className="fixed left-1/2 top-1/2 -translate-x-1/2 -translate-y-1/2 z-50 w-full max-w-md bg-white rounded-2xl shadow-xl p-6 focus:outline-none">
          <div className="flex items-center justify-between mb-5">
            <Dialog.Title className="text-base font-semibold text-slate-900">
              {t('settings.members.inviteDialog.title')}
            </Dialog.Title>
            <Dialog.Close className="text-slate-400 hover:text-slate-600 cursor-pointer">
              <X size={18} />
            </Dialog.Close>
          </div>

          <form onSubmit={handleSubmit((data) => invite.mutateAsync(data))} className="space-y-4" noValidate>
            <Input
              label={t('settings.members.inviteDialog.email')}
              placeholder={t('settings.members.inviteDialog.emailPlaceholder')}
              type="email"
              variant={errors.email ? 'error' : 'default'}
              helperText={errors.email?.message}
              {...register('email', { required: true })}
            />

            <Controller
              name="role"
              control={control}
              render={({ field }) => (
                <Select
                  label={t('settings.members.inviteDialog.role')}
                  options={roleOptions}
                  value={field.value}
                  onValueChange={(v) => field.onChange(v as Role)}
                />
              )}
            />

            <div className="flex gap-3 pt-2">
              <Button type="button" variant="secondary" size="full" onClick={() => onOpenChange(false)}>
                {t('common.cancel')}
              </Button>
              <Button type="submit" size="full" isLoading={isSubmitting}>
                {isSubmitting
                  ? t('settings.members.inviteDialog.submitting')
                  : t('settings.members.inviteDialog.submit')}
              </Button>
            </div>
          </form>
        </Dialog.Content>
      </Dialog.Portal>
    </Dialog.Root>
  )
}
