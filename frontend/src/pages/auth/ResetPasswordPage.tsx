import { useMemo, useState } from 'react'
import { Link, useNavigate, useSearchParams } from 'react-router'
import { useTranslation } from 'react-i18next'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { useMutation, useQueryClient } from '@tanstack/react-query'
import { ArrowRight, Lock } from 'lucide-react'
import { Button } from '../../components/common/Button'
import { Input } from '../../components/common/Input'
import { authApi } from '../../api/auth.api'
import { createResetPasswordSchema, type ResetPasswordFormValues } from '../../schemas/auth.schemas'
import { useApiError } from '../../hooks/useApiError'
import { QUERY_KEYS } from '../../constants/queryKeys'

export default function ResetPasswordPage() {
  const { t } = useTranslation()
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const [searchParams] = useSearchParams()
  const { getErrorMessage } = useApiError()
  const [serverError, setServerError] = useState<string | null>(null)
  const token = searchParams.get('token') ?? ''

  const schema = useMemo(() => createResetPasswordSchema(t), [t])

  const { register, handleSubmit, formState: { errors } } = useForm<ResetPasswordFormValues>({
    resolver: zodResolver(schema),
  })

  const { mutate, isPending } = useMutation({
    mutationFn: (data: ResetPasswordFormValues) => authApi.resetPassword(token, data.password),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: QUERY_KEYS.me })
      navigate('/')
    },
    onError: (error) => setServerError(getErrorMessage(error, 'auth.errors')),
  })

  return (
    <>
      <h1 className="text-2xl font-bold text-slate-900 mb-2">
        {t('auth.resetPassword.title')}
      </h1>
      <p className="text-sm text-slate-500 leading-relaxed mb-6">
        {t('auth.resetPassword.subtitle')}
      </p>

      {serverError && (
        <>
          <p className="mb-4 text-sm text-red-500">{serverError}</p>
          <div className="mb-4">
            <Link
              to="/login"
              className="text-sm text-indigo-500 hover:text-indigo-700 font-medium transition-colors"
            >
              ← {t('auth.checkEmail.backToLogin')}
            </Link>
          </div>
        </>
      )}

      <form
        onSubmit={handleSubmit((data) => { setServerError(null); mutate(data) })}
        className="flex flex-col gap-4"
        noValidate
      >
        <Input
          label={t('auth.resetPassword.password')}
          type="password"
          placeholder="············"
          leftIcon={<Lock size={16} />}
          variant={errors.password ? 'error' : 'default'}
          helperText={errors.password?.message}
          autoComplete="new-password"
          autoFocus
          {...register('password')}
        />

        <Input
          label={t('auth.resetPassword.passwordConfirm')}
          type="password"
          placeholder="············"
          leftIcon={<Lock size={16} />}
          variant={errors.passwordConfirm ? 'error' : 'default'}
          helperText={errors.passwordConfirm?.message}
          autoComplete="new-password"
          {...register('passwordConfirm')}
        />

        <Button
          type="submit"
          size="full"
          isLoading={isPending}
          rightIcon={!isPending ? <ArrowRight size={16} /> : undefined}
        >
          {isPending ? t('auth.resetPassword.submitting') : t('auth.resetPassword.submit')}
        </Button>
      </form>
    </>
  )
}
