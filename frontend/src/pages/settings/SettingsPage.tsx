import { useState } from 'react'
import { useTranslation } from 'react-i18next'
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { UserPlus, Users, Clock } from 'lucide-react'
import { Button } from '../../components/common/Button'
import { Table } from '../../components/common/Table'
import { AlertDialog } from '../../components/common/AlertDialog'
import { Select } from '../../components/common/Select'
import { HeaderActions } from '../../components/common/HeaderActions'
import InviteMemberDialog from '../../components/settings/InviteMemberDialog'
import { usePageHeader } from '../../hooks/usePageHeader'
import { useMe } from '../../hooks/useMe'
import { useApiError } from '../../hooks/useApiError'
import { toast } from '../../hooks/useToast'
import { membersApi } from '../../api/members.api'
import { QUERY_KEYS } from '../../constants/queryKeys'
import type { MemberResponse, PendingInvitationResponse } from '../../types/members'
import type { Role } from '../../types/auth'

export default function SettingsPage() {
  const { t } = useTranslation()
  const { data: me } = useMe()
  const { getErrorMessage } = useApiError()
  const queryClient = useQueryClient()
  const isAdmin = me?.role === 'ADMIN'

  usePageHeader({ breadcrumbs: [{ label: t('settings.title') }] })

  const [inviteOpen, setInviteOpen] = useState(false)
  const [removeTarget, setRemoveTarget] = useState<MemberResponse | null>(null)
  const [cancelTarget, setCancelTarget] = useState<PendingInvitationResponse | null>(null)

  const { data: members = [], isLoading } = useQuery({
    queryKey: QUERY_KEYS.members.all,
    queryFn: membersApi.getAll,
  })

  const { data: pendingInvitations = [] } = useQuery({
    queryKey: QUERY_KEYS.members.invitations,
    queryFn: membersApi.getPendingInvitations,
    enabled: isAdmin,
  })

  const cancelInvitation = useMutation({
    mutationFn: (invitationId: string) => membersApi.cancelInvitation(invitationId),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: QUERY_KEYS.members.invitations })
      toast({ description: t('settings.invitations.cancelSuccess'), variant: 'success' })
      setCancelTarget(null)
    },
    onError: (err) => {
      toast({ description: getErrorMessage(err, 'settings.members.errors'), variant: 'error' })
      setCancelTarget(null)
    },
  })

  const updateRole = useMutation({
    mutationFn: ({ userId, role }: { userId: string; role: Role }) =>
      membersApi.updateRole(userId, { role }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: QUERY_KEYS.members.all })
      toast({ description: t('settings.members.successToasts.roleUpdated'), variant: 'success' })
    },
    onError: (err) => {
      toast({ description: getErrorMessage(err, 'settings.members.errors'), variant: 'error' })
    },
  })

  const removeMember = useMutation({
    mutationFn: (userId: string) => membersApi.remove(userId),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: QUERY_KEYS.members.all })
      toast({ description: t('settings.members.successToasts.memberRemoved'), variant: 'success' })
      setRemoveTarget(null)
    },
    onError: (err) => {
      toast({ description: getErrorMessage(err, 'settings.members.errors'), variant: 'error' })
      setRemoveTarget(null)
    },
  })

  const roleOptions: { value: Role; label: string }[] = [
    { value: 'ADMIN',    label: t('roles.ADMIN') },
    { value: 'EMPLOYEE', label: t('roles.EMPLOYEE') },
  ]

  return (
    <div>
      {isAdmin && (
        <HeaderActions>
          <Button leftIcon={<UserPlus size={14} />} size="sm" onClick={() => setInviteOpen(true)}>
            {t('settings.members.invite')}
          </Button>
        </HeaderActions>
      )}

      <div className="mb-4">
        <h2 className="text-sm font-semibold text-slate-500 uppercase tracking-wide">
          {t('settings.tabs.members')}
        </h2>
      </div>

      <Table>
        <Table.Header>
          <Table.HeaderCell>{t('settings.members.name')}</Table.HeaderCell>
          <Table.HeaderCell>{t('settings.members.email')}</Table.HeaderCell>
          <Table.HeaderCell>{t('settings.members.role')}</Table.HeaderCell>
          <Table.HeaderCell>{t('settings.members.joinedAt')}</Table.HeaderCell>
          {isAdmin && <Table.HeaderCell>{t('settings.members.actions')}</Table.HeaderCell>}
        </Table.Header>
        <Table.Body>
          {isLoading ? (
            <Table.Skeleton rows={3} cols={[{}, {}, { type: 'badge' }, {}, { type: 'action' }]} />
          ) : members.length === 0 ? (
            <Table.Empty
              icon={<Users size={32} />}
              text={t('settings.members.name')}
              colSpan={isAdmin ? 5 : 4}
            />
          ) : (
            members.map((member) => {
              const isMe = member.userId === me?.userId
              return (
                <Table.Row key={member.userId}>
                  <Table.Cell>
                    <span className="font-medium text-slate-900">
                      {member.firstName} {member.lastName}
                    </span>
                    {isMe && (
                      <span className="ml-2 text-xs text-slate-400">(já)</span>
                    )}
                  </Table.Cell>
                  <Table.Cell className="text-slate-500">{member.email}</Table.Cell>
                  <Table.Cell>
                    {isAdmin && !isMe ? (
                      <Select
                        options={roleOptions}
                        value={member.role}
                        onValueChange={(v) =>
                          updateRole.mutate({ userId: member.userId, role: v as Role })
                        }
                      />
                    ) : (
                      <span className={`inline-flex items-center px-2.5 py-0.5 rounded-full text-xs font-medium ${
                        member.role === 'ADMIN'
                          ? 'bg-slate-900 text-white'
                          : 'bg-slate-100 text-slate-600'
                      }`}>
                        {t(`roles.${member.role}`)}
                      </span>
                    )}
                  </Table.Cell>
                  <Table.Cell className="text-slate-500 text-sm">
                    {new Date(member.joinedAt).toLocaleDateString('cs-CZ')}
                  </Table.Cell>
                  {isAdmin && (
                    <Table.Cell>
                      {!isMe && (
                        <button
                          onClick={() => setRemoveTarget(member)}
                          className="text-sm text-red-500 hover:text-red-700 cursor-pointer"
                        >
                          {t('settings.members.remove')}
                        </button>
                      )}
                    </Table.Cell>
                  )}
                </Table.Row>
              )
            })
          )}
        </Table.Body>
      </Table>

      {isAdmin && pendingInvitations.length > 0 && (
        <div className="mt-8">
          <div className="flex items-center gap-2 mb-4">
            <Clock size={14} className="text-slate-400" />
            <h2 className="text-sm font-semibold text-slate-500 uppercase tracking-wide">
              {t('settings.invitations.title')}
            </h2>
          </div>
          <Table>
            <Table.Header>
              <Table.HeaderCell>{t('settings.invitations.email')}</Table.HeaderCell>
              <Table.HeaderCell>{t('settings.invitations.role')}</Table.HeaderCell>
              <Table.HeaderCell>{t('settings.invitations.expiresAt')}</Table.HeaderCell>
              <Table.HeaderCell />
            </Table.Header>
            <Table.Body>
              {pendingInvitations.map((inv) => (
                <Table.Row key={inv.id}>
                  <Table.Cell className="text-slate-900">{inv.email}</Table.Cell>
                  <Table.Cell>
                    <span className={`inline-flex items-center px-2.5 py-0.5 rounded-full text-xs font-medium ${
                      inv.role === 'ADMIN' ? 'bg-slate-900 text-white' : 'bg-slate-100 text-slate-600'
                    }`}>
                      {t(`roles.${inv.role}`)}
                    </span>
                  </Table.Cell>
                  <Table.Cell className="text-slate-500 text-sm">
                    {new Date(inv.expiresAt).toLocaleDateString('cs-CZ')}
                  </Table.Cell>
                  <Table.Cell>
                    <button
                      onClick={() => setCancelTarget(inv)}
                      className="text-sm text-red-500 hover:text-red-700 cursor-pointer"
                    >
                      {t('settings.invitations.cancel')}
                    </button>
                  </Table.Cell>
                </Table.Row>
              ))}
            </Table.Body>
          </Table>
        </div>
      )}

      <InviteMemberDialog open={inviteOpen} onOpenChange={setInviteOpen} />

      <AlertDialog
        open={removeTarget !== null}
        onOpenChange={(open) => { if (!open) setRemoveTarget(null) }}
        title={t('settings.members.remove')}
        description={t('settings.members.removeConfirm')}
        variant="destructive"
        isConfirming={removeMember.isPending}
        onConfirm={() => removeTarget && removeMember.mutate(removeTarget.userId)}
      />

      <AlertDialog
        open={cancelTarget !== null}
        onOpenChange={(open) => { if (!open) setCancelTarget(null) }}
        title={t('settings.invitations.cancel')}
        description={t('settings.invitations.cancelConfirm')}
        variant="destructive"
        isConfirming={cancelInvitation.isPending}
        onConfirm={() => cancelTarget && cancelInvitation.mutate(cancelTarget.id)}
      />
    </div>
  )
}
