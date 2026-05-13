import { useMemo } from 'react'
import { useTranslation } from 'react-i18next'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { useMutation } from '@tanstack/react-query'
import { Lock } from 'lucide-react'
import { Button } from '../../components/common/Button'
import { Input } from '../../components/common/Input'
import { authApi } from '../../api/auth.api'
import { createChangePasswordSchema, type ChangePasswordFormValues } from '../../schemas/auth.schemas'
import { usePageHeader } from '../../hooks/usePageHeader'
import { useApiError } from '../../hooks/useApiError'
import { toast } from '../../hooks/useToast'
import { useMe } from '../../hooks/useMe'

export default function ProfilePage() {
  const { t } = useTranslation()
  const { data: me } = useMe()
  const { getErrorMessage } = useApiError()

  usePageHeader({ breadcrumbs: [{ label: t('profile.title') }] })

  const schema = useMemo(() => createChangePasswordSchema(t), [t])

  const { register, handleSubmit, reset, formState: { errors, isDirty } } = useForm<ChangePasswordFormValues>({
    resolver: zodResolver(schema),
  })

  const { mutate, isPending } = useMutation({
    mutationFn: (data: ChangePasswordFormValues) =>
      authApi.changePassword({ currentPassword: data.currentPassword, newPassword: data.newPassword }),
    onSuccess: () => {
      toast({ description: t('profile.changePassword.successToast'), variant: 'success' })
      reset()
    },
    onError: (err) => {
      toast({ description: getErrorMessage(err, 'auth.errors'), variant: 'error' })
    },
  })

  return (
    <div className="grid grid-cols-1 lg:grid-cols-2 gap-6 max-w-3xl">
      <div>
        <h2 className="text-sm font-semibold text-slate-500 uppercase tracking-wide mb-4">
          {t('profile.info.title')}
        </h2>
        <div className="bg-white border border-slate-200 rounded-xl p-4 flex flex-col gap-1">
          <span className="text-sm font-medium text-slate-900">
            {me?.firstName} {me?.lastName}
          </span>
          <span className="text-sm text-slate-500">{me?.email}</span>
          <span className="text-xs text-slate-400 mt-1">{t(`roles.${me?.role}`)}</span>
        </div>
      </div>

      <div>
        <h2 className="text-sm font-semibold text-slate-500 uppercase tracking-wide mb-4">
          {t('profile.changePassword.title')}
        </h2>
        <div className="bg-white border border-slate-200 rounded-xl p-4">
          <form
            onSubmit={handleSubmit((data) => mutate(data))}
            className="flex flex-col gap-4"
            noValidate
          >
            <Input
              label={t('profile.changePassword.currentPassword')}
              type="password"
              placeholder="············"
              leftIcon={<Lock size={16} />}
              variant={errors.currentPassword ? 'error' : 'default'}
              helperText={errors.currentPassword?.message}
              autoComplete="current-password"
              {...register('currentPassword')}
            />

            <Input
              label={t('profile.changePassword.newPassword')}
              type="password"
              placeholder="············"
              leftIcon={<Lock size={16} />}
              variant={errors.newPassword ? 'error' : 'default'}
              helperText={errors.newPassword?.message}
              autoComplete="new-password"
              {...register('newPassword')}
            />

            <Input
              label={t('profile.changePassword.passwordConfirm')}
              type="password"
              placeholder="············"
              leftIcon={<Lock size={16} />}
              variant={errors.passwordConfirm ? 'error' : 'default'}
              helperText={errors.passwordConfirm?.message}
              autoComplete="new-password"
              {...register('passwordConfirm')}
            />

            <div className="flex justify-end">
              <Button
                type="submit"
                size="sm"
                isLoading={isPending}
                disabled={!isDirty}
              >
                {isPending ? t('profile.changePassword.submitting') : t('profile.changePassword.submit')}
              </Button>
            </div>
          </form>
        </div>
      </div>
    </div>
  )
}
