import { useState } from 'react'
import { useParams, useNavigate } from 'react-router'
import { useTranslation } from 'react-i18next'
import { Pencil, Plus, Trash2 } from 'lucide-react'
import { useGroup, useGroupItems } from '../../hooks/groups/useGroups'
import { useGroupMutations } from '../../hooks/groups/useGroupMutations'
import { usePageHeader } from '../../hooks/usePageHeader'
import { useApiError } from '../../hooks/useApiError'
import { toast } from '../../hooks/useToast'
import { Button } from '../../components/common/Button'
import { HeaderActions } from '../../components/common/HeaderActions'
import { AlertDialog } from '../../components/common/AlertDialog'
import ItemsTable from '../../components/items/ItemsTable'
import Pagination from '../../components/common/Pagination'
import AddItemToGroupDialog from '../../components/groups/AddItemToGroupDialog'
import EditGroupDialog from '../../components/groups/EditGroupDialog'

export default function GroupDetailPage() {
  const { id } = useParams<{ id: string }>()
  const { t } = useTranslation()
  const navigate = useNavigate()
  const { getErrorMessage } = useApiError()
  const [addItemDialogOpen, setAddItemDialogOpen] = useState(false)
  const [editGroupOpen, setEditGroupOpen] = useState(false)
  const [deleteGroupOpen, setDeleteGroupOpen] = useState(false)
  const [page, setPage] = useState(0)

  const { group, isLoading } = useGroup(id)
  const { data: itemsData, isLoading: itemsLoading } = useGroupItems(id, { page, size: 20 })
  const { remove, removeItem } = useGroupMutations()

  usePageHeader({
    breadcrumbs: [
      { label: t('nav.groups'), to: '/groups' },
      { label: group?.name ?? '…' },
    ],
  })

  async function handleDeleteGroup() {
    if (!id) return
    try {
      await remove.mutateAsync(id)
      toast({ description: t('groups.delete.successToast'), variant: 'success' })
      navigate('/groups')
    } catch (err) {
      toast({ description: getErrorMessage(err, 'groups.errors'), variant: 'error' })
    }
  }

  if (isLoading || !group) return null

  return (
    <div>
      <HeaderActions>
        <Button
          leftIcon={<Pencil size={14} />}
          size="sm"
          variant="outline"
          onClick={() => setEditGroupOpen(true)}
        >
          {t('common.edit')}
        </Button>
        <Button
          leftIcon={<Trash2 size={14} />}
          size="sm"
          variant="outline"
          onClick={() => setDeleteGroupOpen(true)}
        >
          {t('groups.delete.button')}
        </Button>
        <Button leftIcon={<Plus size={14} />} size="sm" onClick={() => setAddItemDialogOpen(true)}>
          {t('groups.addItem.button')}
        </Button>
      </HeaderActions>

      {group.description && (
        <p className="text-sm text-slate-500 mb-6">{group.description}</p>
      )}

      <ItemsTable
        items={itemsData?.content ?? []}
        showCollection
        isLoading={itemsLoading}
        removeConfig={{
          onRemove: (item) => removeItem.mutateAsync({ groupId: id!, itemId: item.id }),
          confirmTitle: () => t('groups.removeItem.confirm'),
          confirmDescription: (item) => t('groups.removeItem.description', { name: item.name }),
          successToast: (item) => t('groups.removeItem.successToast', { name: item.name }),
        }}
      />

      {itemsData && (
        <Pagination
          page={itemsData.page}
          totalPages={itemsData.totalPages}
          totalElements={itemsData.totalElements}
          onPageChange={setPage}
        />
      )}

      {id && (
        <AddItemToGroupDialog
          groupId={id}
          open={addItemDialogOpen}
          onOpenChange={setAddItemDialogOpen}
        />
      )}

      <EditGroupDialog
        open={editGroupOpen}
        onOpenChange={setEditGroupOpen}
        group={group}
      />

      <AlertDialog
        open={deleteGroupOpen}
        onOpenChange={setDeleteGroupOpen}
        title={t('groups.delete.confirm')}
        description={t('groups.delete.description', { name: group?.name })}
        onConfirm={handleDeleteGroup}
        isConfirming={remove.isPending}
        variant="destructive"
      />
    </div>
  )
}
