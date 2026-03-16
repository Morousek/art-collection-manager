import { useTranslation } from 'react-i18next'
import type { AxiosError } from 'axios'
import type { ErrorResponse } from '../types/auth'

export function useApiError() {
  const { t } = useTranslation()

  const getErrorCode = (error: unknown): string =>
    (error as AxiosError<ErrorResponse>).response?.data?.code ?? 'UNKNOWN'

  const getErrorMessage = (error: unknown, namespace: string): string => {
    const code = getErrorCode(error)
    return t(`${namespace}.${code}`, { defaultValue: t('common.errors.unknown') })
  }

  return { getErrorCode, getErrorMessage }
}
