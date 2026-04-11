import { useMemo, useState } from 'react'
import { Link, useNavigate } from 'react-router'
import { useTranslation } from 'react-i18next'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { useMutation } from '@tanstack/react-query'
import { ArrowRight, Mail } from 'lucide-react'
import { Button } from '../../components/common/Button'
import { Input } from '../../components/common/Input'
import { authApi } from '../../api/auth.api'
import { createForgotPasswordSchema, type ForgotPasswordFormValues } from '../../schemas/auth.schemas'
import { useApiError } from '../../hooks/useApiError'

export default function ForgotPasswordPage() {
  const { t } = useTranslation()
  const navigate = useNavigate()
  const { getErrorMessage } = useApiError()
  const [serverError, setServerError] = useState<string | null>(null)

  const schema = useMemo(() => createForgotPasswordSchema(t), [t])

  const { register, handleSubmit, formState: { errors } } = useForm<ForgotPasswordFormValues>({
    resolver: zodResolver(schema),
  })

  const { mutate, isPending } = useMutation({
    mutationFn: (data: ForgotPasswordFormValues) => authApi.forgotPassword(data.email),
    onSuccess: () => navigate('/check-email?type=password-reset'),
    onError: (error) => setServerError(getErrorMessage(error, 'auth.errors')),
  })

  return (
    <>
      <h1 className="text-2xl font-bold text-slate-900 mb-2">
        {t('auth.forgotPassword.title')}
      </h1>
      <p className="text-sm text-slate-500 leading-relaxed mb-6">
        {t('auth.forgotPassword.subtitle')}
      </p>

      {serverError && <p className="mb-4 text-sm text-red-500">{serverError}</p>}

      <form
        onSubmit={handleSubmit((data) => { setServerError(null); mutate(data) })}
        className="flex flex-col gap-4"
        noValidate
      >
        <Input
          label={t('auth.forgotPassword.email')}
          type="email"
          placeholder={t('auth.forgotPassword.emailPlaceholder')}
          leftIcon={<Mail size={16} />}
          variant={errors.email ? 'error' : 'default'}
          helperText={errors.email?.message}
          autoComplete="email"
          autoFocus
          {...register('email')}
        />

        <Button
          type="submit"
          size="full"
          isLoading={isPending}
          rightIcon={!isPending ? <ArrowRight size={16} /> : undefined}
        >
          {isPending ? t('auth.forgotPassword.submitting') : t('auth.forgotPassword.submit')}
        </Button>
      </form>

      <div className="mt-6">
        <Link
          to="/login"
          className="text-sm text-indigo-500 hover:text-indigo-700 font-medium transition-colors"
        >
          ← {t('auth.forgotPassword.backToLogin')}
        </Link>
      </div>
    </>
  )
}
