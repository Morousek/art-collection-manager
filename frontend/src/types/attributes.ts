export type AttributeDataType = 'TEXT' | 'NUMBER' | 'DATE' | 'SELECT' | 'BOOLEAN'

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
  options: AttributeOption[]
}

export interface CreateAttributeRequest {
  name: string
  dataType: AttributeDataType
  required: boolean
  options: AttributeOption[]
}

export interface UpdateAttributeRequest {
  name: string
  required: boolean
  options: AttributeOption[]
}

export interface ReorderAttributesRequest {
  items: { id: string; position: number }[]
}
