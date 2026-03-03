import { useTranslation } from 'react-i18next'
import type { AxiosError } from 'axios'
import type { ErrorResponse } from '../types/auth'

export function useApiError() {
  const { t } = useTranslation()

  const getErrorMessage = (error: unknown): string => {
    const code = (error as AxiosError<ErrorResponse>).response?.data?.code ?? 'UNKNOWN'
    return t(`auth.errors.${code}`, { defaultValue: t('auth.errors.UNKNOWN') })
  }

  return { getErrorMessage }
}
