import { useMemo, useState } from 'react'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { useMutation, useQueryClient } from '@tanstack/react-query'
import { useNavigate, Link } from 'react-router'
import { useTranslation } from 'react-i18next'
import { ArrowRight, Mail, Lock } from 'lucide-react'
import { Button } from '../../components/common/Button'
import { Input } from '../../components/common/Input'
import { authApi } from '../../api/auth.api'
import { createLoginSchema, type LoginFormValues } from '../../schemas/auth.schemas'
import { useApiError } from '../../hooks/useApiError'
import { QUERY_KEYS } from '../../constants/queryKeys'
import { toast } from '../../hooks/useToast'

export default function LoginPage() {
  const { t } = useTranslation()
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const { getErrorMessage } = useApiError()
  const [serverError, setServerError] = useState<string | null>(null)

  const schema = useMemo(() => createLoginSchema(t), [t])

  const { register, handleSubmit, formState: { errors } } = useForm<LoginFormValues>({
    resolver: zodResolver(schema),
  })

  const { mutate, isPending } = useMutation({
    mutationFn: authApi.login,
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: QUERY_KEYS.me })
      toast({ variant: 'success', description: t('auth.login.successToast') })
      navigate('/')
    },
    onError: (error) => setServerError(getErrorMessage(error, 'auth.errors')),
  })

  return (
    <>
      <div className="mb-10">
        <h1 className="text-3xl font-bold text-slate-900 mb-2">
          {t('auth.login.title')}
        </h1>
        <p className="text-sm text-slate-500 leading-relaxed whitespace-pre-line">
          {t('auth.login.subtitle')}
        </p>
      </div>

      {serverError && (
        <p className="mb-4 text-sm text-red-500">{serverError}</p>
      )}

      <form
        onSubmit={handleSubmit((data) => { setServerError(null); mutate(data) })}
        className="flex flex-col gap-5"
        noValidate
      >
        <Input
          label={t('auth.login.email')}
          type="email"
          placeholder={t('auth.login.emailPlaceholder')}
          leftIcon={<Mail size={16} />}
          variant={errors.email ? 'error' : 'default'}
          helperText={errors.email?.message}
          autoComplete="email"
          autoFocus
          {...register('email')}
        />

        <div className="flex flex-col gap-1.5">
          <div className="flex items-center justify-between">
            <label htmlFor="login-password" className="text-sm font-medium text-slate-700">
              {t('auth.login.password')}
            </label>
            <Link
              to="/forgot-password"
              tabIndex={-1}
              className="text-sm text-indigo-400 hover:text-slate-600 transition-colors focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-slate-500 rounded"
            >
              {t('auth.login.forgotPassword')}
            </Link>
          </div>
          <Input
            id="login-password"
            type="password"
            placeholder="············"
            leftIcon={<Lock size={16} />}
            variant={errors.password ? 'error' : 'default'}
            helperText={errors.password?.message}
            autoComplete="current-password"
            {...register('password')}
          />
        </div>

        <div className="mt-1">
          <Button
            type="submit"
            size="full"
            isLoading={isPending}
            rightIcon={!isPending ? <ArrowRight size={16} /> : undefined}
          >
            {isPending ? t('auth.login.submitting') : t('auth.login.submit')}
          </Button>
        </div>
      </form>

      <p className="mt-6 text-center text-sm text-slate-500">
        {t('auth.login.noAccount')}{' '}
        <Link
          to="/register"
          className="text-indigo-500 hover:text-indigo-700 font-medium transition-colors"
        >
          {t('auth.login.registerLink')}
        </Link>
      </p>
    </>
  )
}
