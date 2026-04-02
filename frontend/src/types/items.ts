export interface ItemPhotoSummary {
  id: string
  variants: Record<string, string>
}

export interface ItemListResponse {
  id: string
  name: string
  inventoryNumber: string | null
  collectionId: string
  collectionName: string
  createdAt: string
  mainPhoto: ItemPhotoSummary | null
  creators: import('./creators').CreatorSummary[]
}

export interface ItemResponse {
  id: string
  name: string
  inventoryNumber: string | null
  collectionId: string
  customValues: Record<string, unknown>
  creators: import('./creators').ItemCreatorResponse[]
  createdAt: string
  updatedAt: string
}

export interface ItemSuggestResponse {
  id: string
  name: string
  inventoryNumber: string | null
  collectionName: string
  thumbnailUrl: string | null
}

export interface CreateItemRequest {
  name: string
  inventoryNumber?: string | null
  customValues?: Record<string, unknown>
}

export interface UpdateItemRequest {
  name: string
  inventoryNumber?: string | null
  customValues: Record<string, unknown>
}
