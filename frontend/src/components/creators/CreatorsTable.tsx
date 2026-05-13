import { useState } from 'react'
import { useNavigate } from 'react-router'
import { useTranslation } from 'react-i18next'
import { Users, Trash2 } from 'lucide-react'
import { Table } from '../common/Table'
import { AlertDialog } from '../common/AlertDialog'
import { useCreatorMutations } from '../../hooks/creators/useCreatorMutations'
import { useApiError } from '../../hooks/useApiError'
import { toast } from '../../hooks/useToast'
import type { CreatorResponse } from '../../types/creators'
import { CREATOR_TYPE_STYLES } from '../../constants/creators.constants'

interface Props {
  creators: CreatorResponse[]
  isLoading?: boolean
}

const SKELETON_COLS = [
  { type: 'text' as const },
  { type: 'badge' as const },
  { type: 'text' as const },
  { type: 'text' as const },
  { type: 'action' as const },
]


function formatYears(yearFrom: number | null, yearTo: number | null): string {
  if (!yearFrom && !yearTo) return '—'
  if (yearFrom && yearTo) return `${yearFrom}–${yearTo}`
  if (yearFrom) return `${yearFrom}–`
  return `–${yearTo}`
}

export default function CreatorsTable({ creators, isLoading = false }: Props) {
  const { t } = useTranslation()
  const navigate = useNavigate()
  const { getErrorMessage } = useApiError()
  const { remove } = useCreatorMutations()
  const [confirmCreator, setConfirmCreator] = useState<CreatorResponse | null>(null)
  const [isRemoving, setIsRemoving] = useState(false)

  function openConfirm(creator: CreatorResponse, e: React.MouseEvent) {
    e.stopPropagation()
    setConfirmCreator(creator)
  }

  async function handleConfirm() {
    if (!confirmCreator) return
    setIsRemoving(true)
    try {
      await remove.mutateAsync(confirmCreator.id)
      toast({ description: t('creators.delete.successToast'), variant: 'success' })
      setConfirmCreator(null)
    } catch (err) {
      toast({ description: getErrorMessage(err, 'creators.errors'), variant: 'error' })
    } finally {
      setIsRemoving(false)
    }
  }

  return (
    <>
      <Table>
        <Table.Header>
          <Table.HeaderCell>{t('creators.table.name')}</Table.HeaderCell>
          <Table.HeaderCell className="w-36">{t('creators.table.type')}</Table.HeaderCell>
          <Table.HeaderCell className="w-24">{t('creators.table.country')}</Table.HeaderCell>
          <Table.HeaderCell className="w-28">{t('creators.table.years')}</Table.HeaderCell>
          <Table.HeaderCell className="w-10" />
        </Table.Header>

        <Table.Body>
          {isLoading ? (
            <Table.Skeleton rows={5} cols={SKELETON_COLS} />
          ) : creators.length === 0 ? (
            <Table.Empty
              icon={<Users size={24} strokeWidth={1.5} />}
              text={t('creators.emptyTitle')}
              colSpan={5}
            />
          ) : (
            creators.map((creator) => (
              <Table.Row key={creator.id} onClick={() => navigate(`/authors/${creator.id}`)}>
                <Table.Cell className="font-medium text-slate-900">{creator.name}</Table.Cell>

                <Table.Cell>
                  <span className={`inline-flex items-center px-2 py-0.5 rounded-full text-xs font-medium ${CREATOR_TYPE_STYLES[creator.type]}`}>
                    {t(`creators.types.${creator.type}`)}
                  </span>
                </Table.Cell>

                <Table.Cell className="text-xs text-slate-500">{creator.country ?? '—'}</Table.Cell>

                <Table.Cell className="text-xs text-slate-500 font-mono">
                  {formatYears(creator.yearFrom, creator.yearTo)}
                </Table.Cell>

                <Table.Cell>
                  <button
                    onClick={(e) => openConfirm(creator, e)}
                    className="opacity-0 group-hover:opacity-100 p-1 text-slate-400 hover:text-red-500 cursor-pointer rounded transition-opacity"
                  >
                    <Trash2 size={14} />
                  </button>
                </Table.Cell>
              </Table.Row>
            ))
          )}
        </Table.Body>
      </Table>

      <AlertDialog
        open={!!confirmCreator}
        onOpenChange={(open) => { if (!open) setConfirmCreator(null) }}
        title={t('creators.delete.confirm')}
        description={confirmCreator ? t('creators.delete.description', { name: confirmCreator.name }) : ''}
        onConfirm={handleConfirm}
        isConfirming={isRemoving}
        variant="destructive"
      />
    </>
  )
}
