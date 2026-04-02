export type CreatorType = 'INDIVIDUAL' | 'ORGANIZATION'

export interface CreatorResponse {
  id: string
  type: CreatorType
  firstName: string | null
  lastName: string | null
  name: string
  yearFrom: number | null
  yearTo: number | null
  country: string | null
  biography: string | null
  createdAt: string
  updatedAt: string
}

export interface CreatorSummary {
  id: string
  name: string
  type: CreatorType
}

export interface CreatorSuggestResponse {
  id: string
  name: string
  type: CreatorType
}

export interface ItemCreatorResponse {
  creatorId: string
  name: string
  type: CreatorType
  role: string | null
}

export interface CreateCreatorRequest {
  type: CreatorType
  firstName?: string | null
  lastName?: string | null
  name?: string | null
  yearFrom?: number | null
  yearTo?: number | null
  country?: string | null
  biography?: string | null
}

export interface UpdateCreatorRequest extends CreateCreatorRequest {}

export interface AddItemCreatorRequest {
  creatorId: string
  role?: string | null
}
