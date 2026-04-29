import { useRouteError } from 'react-router'
import { useTranslation } from 'react-i18next'

export default function ErrorPage() {
  const { t } = useTranslation()
  const error = useRouteError()
  const isDev = import.meta.env.DEV

  return (
    <div className="min-h-screen flex items-center justify-center bg-slate-50 p-6">
      <div className="max-w-md w-full bg-white rounded-xl shadow-sm border border-slate-200 p-8 space-y-3 text-center">
        <p className="text-4xl">⚠️</p>
        <h1 className="text-lg font-semibold text-slate-900">{t('common.errorPage.title')}</h1>
        <p className="text-sm text-slate-500">{t('common.errorPage.subtitle')}</p>
        {isDev && error instanceof Error && (
          <pre className="text-left text-xs bg-slate-100 rounded-lg p-3 overflow-auto text-red-600">
            {error.message}
          </pre>
        )}
        <button
          onClick={() => window.location.assign('/')}
          className="text-sm text-blue-600 hover:underline"
        >
          {t('common.errorPage.goHome')}
        </button>
      </div>
    </div>
  )
}
