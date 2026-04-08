import { useState } from 'react'
import { useParams, Link } from 'react-router'
import { useTranslation } from 'react-i18next'
import { RotateCcw, ArrowUpRight, ArrowDownLeft } from 'lucide-react'
import { useLoan } from '../../hooks/loans/useLoans'
import { useLoanMutations } from '../../hooks/loans/useLoanMutations'
import { usePageHeader } from '../../hooks/usePageHeader'
import { useApiError } from '../../hooks/useApiError'
import { toast } from '../../hooks/useToast'
import { Button } from '../../components/common/Button'
import { HeaderActions } from '../../components/common/HeaderActions'
import { Table } from '../../components/common/Table'
import LoanStatusBadge from '../../components/loans/LoanStatusBadge'
import ReturnLoanDialog from '../../components/loans/ReturnLoanDialog'
import type { LoanItemResponse } from '../../types/loans'

const SKELETON_COLS = [
  { type: 'text' as const },
  { type: 'text' as const },
  { type: 'text' as const },
  { type: 'action' as const },
]

export default function LoanDetailPage() {
  const { id } = useParams<{ id: string }>()
  const { t } = useTranslation()
  const { getErrorMessage } = useApiError()
  const { loan, isLoading } = useLoan(id)
  const { returnLoan, returnLoanItem } = useLoanMutations()

  const [returnAllOpen, setReturnAllOpen] = useState(false)
  const [returningItem, setReturningItem] = useState<LoanItemResponse | null>(null)

  usePageHeader({
    breadcrumbs: [
      { label: t('nav.loans'), to: '/loans' },
      { label: loan?.counterparty.name ?? '…' },
    ],
  })

  async function handleReturnAll(returnedAt: string | null) {
    if (!id) return
    try {
      await returnLoan.mutateAsync({ id, data: { returnedAt } })
      toast({ description: t('loans.return.successToast'), variant: 'success' })
      setReturnAllOpen(false)
    } catch (err) {
      toast({ description: getErrorMessage(err, 'loans.errors'), variant: 'error' })
    }
  }

  async function handleReturnItem(returnedAt: string | null) {
    if (!id || !returningItem) return
    try {
      await returnLoanItem.mutateAsync({ loanId: id, loanItemId: returningItem.id, data: { returnedAt } })
      toast({ description: t('loans.return.itemSuccessToast'), variant: 'success' })
      setReturningItem(null)
    } catch (err) {
      toast({ description: getErrorMessage(err, 'loans.errors'), variant: 'error' })
    }
  }

  if (isLoading) {
    return (
      <div className="space-y-4">
        <div className="h-8 w-64 rounded-lg bg-slate-100 animate-pulse" />
        <div className="h-4 w-40 rounded bg-slate-100 animate-pulse" />
      </div>
    )
  }

  if (!loan) return null

  const isActive = loan.status !== 'RETURNED'
  const TypeIcon = loan.loanType === 'OUTGOING' ? ArrowUpRight : ArrowDownLeft

  return (
    <div>
      <HeaderActions>
        {isActive && (
          <Button
            leftIcon={<RotateCcw size={14} />}
            size="sm"
            variant="outline"
            onClick={() => setReturnAllOpen(true)}
          >
            {t('loans.return.buttonAll')}
          </Button>
        )}
      </HeaderActions>

      {/* Header */}
      <div className="mb-6">
        <div className="flex items-center gap-3 mb-2">
          <Link
            to={`/counterparties/${loan.counterparty.id}`}
            className="text-xl font-bold text-slate-900 hover:text-slate-600"
          >
            {loan.counterparty.name}
          </Link>
          <LoanStatusBadge status={loan.status} />
        </div>
        <div className="flex items-center gap-2 text-sm text-slate-500">
          <TypeIcon size={14} />
          <span>{t(`loans.types.${loan.loanType}`)}</span>
          <span className="text-slate-300">·</span>
          <span>{t(`counterparties.types.${loan.counterparty.type}`)}</span>
        </div>
      </div>

      {/* Metadata */}
      <div className="grid grid-cols-2 sm:grid-cols-4 gap-4 mb-6 p-4 bg-white border border-slate-200 rounded-xl">
        <div>
          <p className="text-[11px] font-semibold text-slate-400 uppercase tracking-wide mb-0.5">
            {t('loans.fields.loanedAt')}
          </p>
          <p className="text-sm text-slate-900">
            {new Date(loan.loanedAt).toLocaleDateString('cs-CZ')}
          </p>
        </div>
        <div>
          <p className="text-[11px] font-semibold text-slate-400 uppercase tracking-wide mb-0.5">
            {t('loans.fields.expectedReturnAt')}
          </p>
          <p className="text-sm text-slate-900">
            {loan.expectedReturnAt
              ? new Date(loan.expectedReturnAt).toLocaleDateString('cs-CZ')
              : '—'}
          </p>
        </div>
        {loan.returnedAt && (
          <div>
            <p className="text-[11px] font-semibold text-slate-400 uppercase tracking-wide mb-0.5">
              {t('loans.detail.returnedAt')}
            </p>
            <p className="text-sm text-slate-900">
              {new Date(loan.returnedAt).toLocaleDateString('cs-CZ')}
            </p>
          </div>
        )}
        {loan.purpose && (
          <div>
            <p className="text-[11px] font-semibold text-slate-400 uppercase tracking-wide mb-0.5">
              {t('loans.fields.purpose')}
            </p>
            <p className="text-sm text-slate-900">{loan.purpose}</p>
          </div>
        )}
      </div>

      {loan.notes && (
        <p className="text-sm text-slate-500 mb-6 px-1">{loan.notes}</p>
      )}

      {/* Items table */}
      <h2 className="text-xs font-semibold text-slate-400 uppercase tracking-widest mb-3">
        {t('loans.detail.items')}
      </h2>

      <Table>
        <Table.Header>
          <Table.HeaderCell>{t('loans.detail.itemName')}</Table.HeaderCell>
          <Table.HeaderCell>{t('loans.detail.collection')}</Table.HeaderCell>
          <Table.HeaderCell>{t('loans.detail.itemReturned')}</Table.HeaderCell>
          {isActive && <Table.HeaderCell />}
        </Table.Header>
        <Table.Body>
          {loan.items.map((loanItem) => (
            <Table.Row key={loanItem.id}>
              <Table.Cell>
                <Link
                  to={`/items/${loanItem.itemId}`}
                  onClick={(e) => e.stopPropagation()}
                  className="font-medium text-slate-900 hover:text-slate-600 hover:underline"
                >
                  {loanItem.itemName}
                </Link>
              </Table.Cell>
              <Table.Cell className="text-slate-500">{loanItem.collectionName}</Table.Cell>
              <Table.Cell>
                {loanItem.returnedAt ? (
                  <div className="flex items-center gap-2">
                    <span className="inline-flex items-center px-2 py-0.5 rounded-full text-[11px] font-medium bg-slate-100 text-slate-500">
                      {t('loans.status.RETURNED')}
                    </span>
                    <span className="text-xs text-slate-400">
                      {new Date(loanItem.returnedAt).toLocaleDateString('cs-CZ')}
                    </span>
                  </div>
                ) : (
                  <span className="inline-flex items-center px-2 py-0.5 rounded-full text-[11px] font-medium bg-emerald-50 text-emerald-700">
                    {t('loans.status.ACTIVE')}
                  </span>
                )}
              </Table.Cell>
              {isActive && (
                <Table.Cell className="text-right">
                  {!loanItem.returnedAt && (
                    <Button
                      size="sm"
                      variant="outline"
                      leftIcon={<RotateCcw size={12} />}
                      onClick={() => setReturningItem(loanItem)}
                    >
                      {t('loans.return.button')}
                    </Button>
                  )}
                </Table.Cell>
              )}
            </Table.Row>
          ))}
        </Table.Body>
      </Table>

      {/* Return all dialog */}
      <ReturnLoanDialog
        open={returnAllOpen}
        onOpenChange={setReturnAllOpen}
        onConfirm={handleReturnAll}
        isConfirming={returnLoan.isPending}
      />

      {/* Return single item dialog */}
      <ReturnLoanDialog
        open={!!returningItem}
        onOpenChange={(o) => { if (!o) setReturningItem(null) }}
        onConfirm={handleReturnItem}
        isConfirming={returnLoanItem.isPending}
      />
    </div>
  )
}
