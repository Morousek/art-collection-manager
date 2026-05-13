import type { AttributeDataType } from '../types/attributes'

export const ATTRIBUTE_DATA_TYPE_COLORS: Record<AttributeDataType, string> = {
  TEXT:    'bg-sky-50 text-sky-700',
  NUMBER:  'bg-violet-50 text-violet-700',
  DATE:    'bg-amber-50 text-amber-700',
  SELECT:  'bg-emerald-50 text-emerald-700',
  BOOLEAN: 'bg-pink-50 text-pink-700',
}
