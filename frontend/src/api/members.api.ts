import { client } from './client'
import type { AcceptInviteRequest, InviteRequest, MemberResponse, PendingInvitationResponse, UpdateMemberRoleRequest } from '../types/members'

export const membersApi = {
  getAll: (): Promise<MemberResponse[]> =>
    client.get<MemberResponse[]>('/members').then((r) => r.data),

  invite: (data: InviteRequest) => client.post('/members/invite', data),

  updateRole: (userId: string, data: UpdateMemberRoleRequest) =>
    client.patch(`/members/${userId}/role`, data),

  remove: (userId: string) => client.delete(`/members/${userId}`),

  acceptInvite: (data: AcceptInviteRequest) => client.post('/auth/accept-invite', data),

  getPendingInvitations: (): Promise<PendingInvitationResponse[]> =>
    client.get<PendingInvitationResponse[]>('/members/invitations').then((r) => r.data),

  cancelInvitation: (invitationId: string) =>
    client.delete(`/members/invitations/${invitationId}`),
}
