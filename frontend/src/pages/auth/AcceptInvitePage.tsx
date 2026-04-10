import { useState } from 'react'
import { useForm } from 'react-hook-form'
import { useMutation } from '@tanstack/react-query'
import { useNavigate, useSearchParams } from 'react-router'
import { useTranslation } from 'react-i18next'
import { ArrowRight, Lock, User } from 'lucide-react'
import { Button } from '../../components/common/Button'
import { Input } from '../../components/common/Input'
import { membersApi } from '../../api/members.api'
import { useApiError } from '../../hooks/useApiError'
import { useQueryClient } from '@tanstack/react-query'
import { QUERY_KEYS } from '../../constants/queryKeys'

interface AcceptInviteFormValues {
  firstName: string
  lastName: string
  password: string
}

export default function AcceptInvitePage() {
  const { t } = useTranslation()
  const navigate = useNavigate()
  const [searchParams] = useSearchParams()
  const { getErrorMessage } = useApiError()
  const queryClient = useQueryClient()
  const [serverError, setServerError] = useState<string | null>(null)

  const token = searchParams.get('token') ?? ''

  const { register, handleSubmit, formState: { errors } } = useForm<AcceptInviteFormValues>()

  const { mutate, isPending } = useMutation({
    mutationFn: (data: AcceptInviteFormValues) =>
      membersApi.acceptInvite({ token, ...data }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: QUERY_KEYS.me })
      navigate('/dashboard', { replace: true })
    },
    onError: (error) => setServerError(getErrorMessage(error, 'acceptInvite.errors')),
  })

  if (!token) {
    return (
      <div className="text-center">
        <p className="text-sm text-red-500">{t('acceptInvite.errors.INVITATION_NOT_FOUND')}</p>
      </div>
    )
  }

  return (
    <>
      <div className="mb-8">
        <h1 className="text-3xl font-bold text-slate-900 mb-2">
          {t('acceptInvite.title')}
        </h1>
        <p className="text-sm text-slate-500 leading-relaxed">
          {t('acceptInvite.subtitle')}
        </p>
      </div>

      {serverError && (
        <p className="mb-4 text-sm text-red-500">{serverError}</p>
      )}

      <form
        onSubmit={handleSubmit((data) => { setServerError(null); mutate(data) })}
        className="flex flex-col gap-4"
        noValidate
      >
        <Input
          label={t('auth.register.firstName')}
          type="text"
          leftIcon={<User size={16} />}
          variant={errors.firstName ? 'error' : 'default'}
          helperText={errors.firstName?.message}
          autoComplete="given-name"
          autoFocus
          {...register('firstName', { required: true })}
        />
        <Input
          label={t('auth.register.lastName')}
          type="text"
          leftIcon={<User size={16} />}
          variant={errors.lastName ? 'error' : 'default'}
          helperText={errors.lastName?.message}
          autoComplete="family-name"
          {...register('lastName', { required: true })}
        />

        <Input
          label={t('auth.register.password')}
          type="password"
          placeholder="············"
          leftIcon={<Lock size={16} />}
          variant={errors.password ? 'error' : 'default'}
          helperText={errors.password?.message}
          autoComplete="new-password"
          {...register('password', { required: true, minLength: 8 })}
        />

        <div className="mt-2">
          <Button
            type="submit"
            size="full"
            isLoading={isPending}
            rightIcon={!isPending ? <ArrowRight size={16} /> : undefined}
          >
            {isPending ? t('acceptInvite.submitting') : t('acceptInvite.submit')}
          </Button>
        </div>
      </form>
    </>
  )
}
