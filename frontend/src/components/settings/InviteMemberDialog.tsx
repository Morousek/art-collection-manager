import { useForm, Controller } from 'react-hook-form'
import { useTranslation } from 'react-i18next'
import { useMutation, useQueryClient } from '@tanstack/react-query'
import { Button } from '../common/Button'
import { Input } from '../common/Input'
import { Select } from '../common/Select'
import { DialogShell } from '../common/DialogShell'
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

// Inner form — unmounts on close, so state resets naturally without useEffect
function InviteMemberForm({ onClose }: { onClose: () => void }) {
  const { t } = useTranslation()
  const { getErrorMessage } = useApiError()
  const queryClient = useQueryClient()

  const { register, handleSubmit, control, formState: { errors, isSubmitting } } =
    useForm<InviteRequest>({ defaultValues: { email: '', role: 'EMPLOYEE' } })

  const invite = useMutation({
    mutationFn: membersApi.invite,
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: QUERY_KEYS.members.all })
      toast({ description: t('settings.members.inviteDialog.successToast'), variant: 'success' })
      onClose()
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
    <form onSubmit={handleSubmit((data) => invite.mutateAsync(data))} className="space-y-4" noValidate>
      <Input
        label={t('settings.members.inviteDialog.email')}
        placeholder={t('settings.members.inviteDialog.emailPlaceholder')}
        type="email"
        variant={errors.email ? 'error' : 'default'}
        helperText={errors.email?.message}
        autoFocus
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
        <Button type="button" variant="secondary" size="full" onClick={onClose}>
          {t('common.cancel')}
        </Button>
        <Button type="submit" size="full" isLoading={isSubmitting}>
          {isSubmitting
            ? t('settings.members.inviteDialog.submitting')
            : t('settings.members.inviteDialog.submit')}
        </Button>
      </div>
    </form>
  )
}

export default function InviteMemberDialog({ open, onOpenChange }: Props) {
  const { t } = useTranslation()

  return (
    <DialogShell open={open} onOpenChange={onOpenChange} title={t('settings.members.inviteDialog.title')}>
      {open && <InviteMemberForm onClose={() => onOpenChange(false)} />}
    </DialogShell>
  )
}
