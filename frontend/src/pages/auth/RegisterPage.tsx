import { useMemo, useState } from 'react'
import { useForm, useWatch } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { useMutation } from '@tanstack/react-query'
import { useNavigate, Link } from 'react-router'
import { useTranslation } from 'react-i18next'
import { ArrowRight, Mail, Lock, User, Building2 } from 'lucide-react'
import { Button } from '../../components/common/Button'
import { Input } from '../../components/common/Input'
import { authApi } from '../../api/auth.api'
import { createRegisterSchema, type RegisterFormValues } from '../../schemas/auth.schemas'
import { useApiError } from '../../hooks/useApiError'
import { cn } from '../../utils/cn'

export default function RegisterPage() {
  const { t } = useTranslation()
  const navigate = useNavigate()
  const { getErrorMessage } = useApiError()
  const [serverError, setServerError] = useState<string | null>(null)

  const schema = useMemo(() => createRegisterSchema(t), [t])

  const { register, control, handleSubmit, setValue, formState: { errors } } = useForm<RegisterFormValues>({
    resolver: zodResolver(schema),
  })

  const organizationType = useWatch({ control, name: 'organizationType' })

  const { mutate, isPending } = useMutation({
    mutationFn: (data: RegisterFormValues) => authApi.register(data),
    onSuccess: (_, variables) => {
      navigate(`/check-email?type=verification&email=${encodeURIComponent(variables.email)}`)
    },
    onError: (error) => setServerError(getErrorMessage(error, 'auth.errors')),
  })

  return (
    <>
      <div className="mb-8">
        <h1 className="text-3xl font-bold text-slate-900 mb-2">
          {t('auth.register.title')}
        </h1>
        <p className="text-sm text-slate-500 leading-relaxed">
          {t('auth.register.subtitle')}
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
        <div className="grid grid-cols-2 gap-3">
          <Input
            label={t('auth.register.firstName')}
            type="text"
            leftIcon={<User size={16} />}
            variant={errors.firstName ? 'error' : 'default'}
            helperText={errors.firstName?.message}
            autoComplete="given-name"
            autoFocus
            {...register('firstName')}
          />
          <Input
            label={t('auth.register.lastName')}
            type="text"
            variant={errors.lastName ? 'error' : 'default'}
            helperText={errors.lastName?.message}
            autoComplete="family-name"
            {...register('lastName')}
          />
        </div>

        <Input
          label={t('auth.register.email')}
          type="email"
          placeholder={t('auth.register.emailPlaceholder')}
          leftIcon={<Mail size={16} />}
          variant={errors.email ? 'error' : 'default'}
          helperText={errors.email?.message}
          autoComplete="email"
          {...register('email')}
        />

        <Input
          label={t('auth.register.password')}
          type="password"
          placeholder="············"
          leftIcon={<Lock size={16} />}
          variant={errors.password ? 'error' : 'default'}
          helperText={errors.password?.message}
          autoComplete="new-password"
          {...register('password')}
        />

        <Input
          label={t('auth.register.organizationName')}
          type="text"
          placeholder={t('auth.register.organizationNamePlaceholder')}
          leftIcon={<Building2 size={16} />}
          variant={errors.organizationName ? 'error' : 'default'}
          helperText={errors.organizationName?.message}
          {...register('organizationName')}
        />

        <div className="flex flex-col gap-1.5">
          <span className="text-sm font-medium text-slate-700">
            {t('auth.register.organizationType.label')}
          </span>
          <div className="flex gap-3">
            {(['INDIVIDUAL', 'ORGANIZATION'] as const).map((type) => (
              <button
                key={type}
                type="button"
                onClick={() => setValue('organizationType', type, { shouldValidate: true })}
                className={cn(
                  'flex-1 h-11 rounded-lg border text-sm font-medium transition-all duration-150',
                  'focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-slate-500',
                  organizationType === type
                    ? 'border-slate-900 bg-slate-900 text-white'
                    : 'border-slate-300 bg-white text-slate-700 hover:bg-slate-50'
                )}
              >
                {t(`auth.register.organizationType.${type}`)}
              </button>
            ))}
          </div>
          {errors.organizationType && (
            <p className="text-xs text-red-500">{errors.organizationType.message}</p>
          )}
        </div>

        <div className="mt-2">
          <Button
            type="submit"
            size="full"
            isLoading={isPending}
            rightIcon={!isPending ? <ArrowRight size={16} /> : undefined}
          >
            {isPending ? t('auth.register.submitting') : t('auth.register.submit')}
          </Button>
        </div>
      </form>

      <p className="mt-6 text-center text-sm text-slate-500">
        {t('auth.register.hasAccount')}{' '}
        <Link
          to="/login"
          className="text-indigo-500 hover:text-indigo-700 font-medium transition-colors"
        >
          {t('auth.register.loginLink')}
        </Link>
      </p>
    </>
  )
}
