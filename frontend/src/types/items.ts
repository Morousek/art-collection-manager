export interface ItemListResponse {
  id: string
  name: string
  inventoryNumber: string | null
  createdAt: string
}

export interface ItemResponse {
  id: string
  name: string
  inventoryNumber: string | null
  collectionId: string
  customValues: Record<string, unknown>
  createdAt: string
  updatedAt: string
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
