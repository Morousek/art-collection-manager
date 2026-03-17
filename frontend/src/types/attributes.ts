export const ATTRIBUTE_DATA_TYPES = ['TEXT', 'NUMBER', 'DATE', 'SELECT', 'BOOLEAN'] as const
export const ATTRIBUTE_SECTIONS = ['GENERAL', 'PARAMETERS', 'CONDITION', 'OTHER'] as const

export type AttributeDataType = 'TEXT' | 'NUMBER' | 'DATE' | 'SELECT' | 'BOOLEAN'

export type AttributeSection = 'GENERAL' | 'PARAMETERS' | 'CONDITION' | 'OTHER'

export interface AttributeOption {
  label: string
  value: string
}

export interface CollectionAttribute {
  id: string
  name: string
  key: string
  dataType: AttributeDataType
  required: boolean
  position: number
  system: boolean
  section: AttributeSection
  options: AttributeOption[]
}

export interface CreateAttributeRequest {
  name: string
  dataType: AttributeDataType
  required: boolean
  options: AttributeOption[]
  section?: AttributeSection
}

export interface UpdateAttributeRequest {
  name: string
  required: boolean
  options: AttributeOption[]
  section?: AttributeSection
}

export interface ReorderAttributesRequest {
  items: { id: string; position: number }[]
}
