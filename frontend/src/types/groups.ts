export interface GroupResponse {
  id: string
  name: string
  description: string | null
  itemCount: number
  createdAt: string
  updatedAt: string
}

export interface GroupSummaryResponse {
  id: string
  name: string
}

export interface CreateGroupRequest {
  name: string
  description?: string | null
}

export interface UpdateGroupRequest {
  name: string
  description?: string | null
}
