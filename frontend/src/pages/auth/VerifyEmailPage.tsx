import { useEffect } from 'react'
import { Link, useNavigate, useSearchParams } from 'react-router'
import { useTranslation } from 'react-i18next'
import { useMutation, useQueryClient } from '@tanstack/react-query'
import { CheckCircle, XCircle, Loader2 } from 'lucide-react'
import { authApi } from '../../api/auth.api'
import { useApiError } from '../../hooks/useApiError'
import { QUERY_KEYS } from '../../constants/queryKeys'

export default function VerifyEmailPage() {
  const { t } = useTranslation()
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const [searchParams] = useSearchParams()
  const { getErrorMessage } = useApiError()
  const token = searchParams.get('token') ?? ''

  const { mutate, isPending, isSuccess, isError, error } = useMutation({
    mutationFn: () => authApi.verifyEmail(token),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: QUERY_KEYS.me })
      setTimeout(() => navigate('/'), 1500)
    },
  })

  useEffect(() => {
    if (token) mutate()
  }, [token, mutate])

  return (
    <div className="text-center">
      {isPending && (
        <>
          <Loader2 size={40} className="text-slate-400 animate-spin mx-auto mb-6" />
          <p className="text-slate-600">{t('auth.verify.verifying')}</p>
        </>
      )}

      {isSuccess && (
        <>
          <CheckCircle size={40} className="text-green-500 mx-auto mb-6" />
          <h1 className="text-2xl font-bold text-slate-900 mb-2">
            {t('auth.verify.success')}
          </h1>
          <p className="text-sm text-slate-500">{t('auth.verify.successSubtitle')}</p>
        </>
      )}

      {isError && (
        <>
          <XCircle size={40} className="text-red-500 mx-auto mb-6" />
          <h1 className="text-2xl font-bold text-slate-900 mb-2">
            {t('auth.verify.errorTitle')}
          </h1>
          <p className="text-sm text-slate-500 mb-6">{getErrorMessage(error, 'auth.errors')}</p>
          <Link
            to="/login"
            className="text-sm text-indigo-500 hover:text-indigo-700 font-medium transition-colors"
          >
            ← {t('auth.verify.backToLogin')}
          </Link>
        </>
      )}
    </div>
  )
}
