import { useTranslation } from 'react-i18next'
import { createElement } from 'react'
import { useApiError } from '../useApiError'
import { toast } from '../useToast'
import type { CollectionAttribute } from '../../types/attributes'

/**
 * Returns a function that shows an appropriate error toast for item mutations.
 * For VALIDATION_ERROR responses with field errors, it renders a labelled list
 * of per-attribute errors; otherwise falls back to a generic error message.
 */
export function useItemErrorToast(attributes: CollectionAttribute[]) {
  const { t } = useTranslation()
  const { getErrorCode, getErrorMessage, getFieldErrors } = useApiError()

  return function showError(err: unknown) {
    const fieldErrors = getFieldErrors(err)

    if (getErrorCode(err) === 'VALIDATION_ERROR' && fieldErrors.length > 0) {
      const items = fieldErrors.map((e, i) => {
        const key = e.field.replace(/^customValues\./, '')
        const attr = attributes.find((a) => a.key === key)
        const label = attr
          ? (attr.system ? t(`attributes.system.${key}`, { defaultValue: attr.name }) : attr.name)
          : key
        return createElement(
          'li',
          { key: i },
          `${label}: ${t(`common.attributeValidation.${e.code}`, { defaultValue: e.code })}`,
        )
      })

      toast({
        title: t('items.errors.VALIDATION_ERROR'),
        description: createElement('ul', { className: 'mt-1 list-disc list-inside space-y-0.5' }, ...items),
        variant: 'error',
      })
    } else {
      toast({ description: getErrorMessage(err, 'items.errors'), variant: 'error' })
    }
  }
}
