import type { Role } from './auth'

export interface MemberResponse {
  userId: string
  firstName: string
  lastName: string
  email: string
  role: Role
  joinedAt: string
}

export interface InviteRequest {
  email: string
  role: Role
}

export interface UpdateMemberRoleRequest {
  role: Role
}

export interface AcceptInviteRequest {
  token: string
  firstName: string
  lastName: string
  password: string
}

export interface PendingInvitationResponse {
  id: string
  email: string
  role: Role
  expiresAt: string
}
