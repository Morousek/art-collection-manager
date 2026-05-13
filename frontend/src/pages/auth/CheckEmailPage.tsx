import { useState } from 'react'
import { Link, useSearchParams } from 'react-router'
import { useTranslation } from 'react-i18next'
import { useMutation } from '@tanstack/react-query'
import { Mail } from 'lucide-react'
import { Button } from '../../components/common/Button'
import { authApi } from '../../api/auth.api'
import { useApiError } from '../../hooks/useApiError'

export default function CheckEmailPage() {
  const { t } = useTranslation()
  const [searchParams] = useSearchParams()
  const { getErrorMessage } = useApiError()
  const [resentSuccess, setResentSuccess] = useState(false)
  const [resendError, setResendError] = useState<string | null>(null)

  const type = searchParams.get('type') ?? 'verification'
  const email = searchParams.get('email') ?? ''
  const isVerification = type === 'verification'

  const { mutate: resend, isPending } = useMutation({
    mutationFn: () => authApi.resendVerification(email),
    onSuccess: () => { setResentSuccess(true); setResendError(null) },
    onError: (error) => setResendError(getErrorMessage(error, 'auth.errors')),
  })

  return (
    <>
      <div className="flex items-center justify-center w-12 h-12 rounded-full bg-slate-100 mb-6">
        <Mail size={24} className="text-slate-700" />
      </div>

      <h1 className="text-2xl font-bold text-slate-900 mb-2">
        {isVerification
          ? t('auth.checkEmail.titleVerification')
          : t('auth.checkEmail.titlePasswordReset')}
      </h1>
      <p className="text-sm text-slate-500 leading-relaxed whitespace-pre-line mb-6">
        {isVerification
          ? t('auth.checkEmail.subtitleVerification', { email })
          : t('auth.checkEmail.subtitlePasswordReset')}
      </p>

      {resendError && <p className="mb-4 text-sm text-red-500">{resendError}</p>}
      {resentSuccess && <p className="mb-4 text-sm text-green-600">{t('auth.checkEmail.resentSuccess')}</p>}

      {isVerification && (
        <div className="mb-6">
          <Button
            type="button"
            size="full"
            variant="secondary"
            isLoading={isPending}
            onClick={() => { setResentSuccess(false); setResendError(null); resend() }}
          >
            {isPending ? t('auth.checkEmail.resending') : t('auth.checkEmail.resend')}
          </Button>
        </div>
      )}

      <Link
        to="/login"
        className="text-sm text-indigo-500 hover:text-indigo-700 font-medium transition-colors"
      >
        ← {t('auth.checkEmail.backToLogin')}
      </Link>
    </>
  )
}
