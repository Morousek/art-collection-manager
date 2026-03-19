export type CollectionType = 'ARTWORK' | 'NUMISMATICS' | 'PHILATELY' | 'MINERALS' | 'OTHER'

export interface CollectionResponse {
  id: string
  name: string
  description: string | null
  type: CollectionType
  parentId: string | null
  parentName: string | null
  rootCollectionId: string
  childCount: number
  itemCount: number
  createdAt: string
  updatedAt: string
}

export interface CreateCollectionRequest {
  name: string
  description?: string
  type: CollectionType
  parentId?: string
}

export interface UpdateCollectionRequest {
  name: string
  description?: string
  type: CollectionType
}

export interface CollectionTreeNode extends CollectionResponse {
  children: CollectionTreeNode[]
}
