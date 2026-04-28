import { useTranslation } from 'react-i18next'
import type { AxiosError } from 'axios'
import type { ErrorResponse, ValidationErrorResponse } from '../types/auth'

export function useApiError() {
  const { t } = useTranslation()

  const getErrorCode = (error: unknown): string =>
    (error as AxiosError<ErrorResponse>).response?.data?.code ?? 'UNKNOWN'

  const getErrorMessage = (error: unknown, namespace: string): string => {
    const code = getErrorCode(error)
    return t(`${namespace}.${code}`, { defaultValue: t('common.errors.unknown') })
  }

  const getFieldErrors = (error: unknown): Array<{ field: string; code: string }> =>
    (error as AxiosError<ValidationErrorResponse>).response?.data?.errors ?? []

  return { getErrorCode, getErrorMessage, getFieldErrors }
}
