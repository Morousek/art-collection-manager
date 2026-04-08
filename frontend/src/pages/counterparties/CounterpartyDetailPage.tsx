import { useState } from 'react'
import { useParams, useNavigate } from 'react-router'
import { useTranslation } from 'react-i18next'
import { Mail, Phone, Archive, ArrowUpRight, ArrowDownLeft, Pencil } from 'lucide-react'
import { useCounterparty } from '../../hooks/counterparties/useCounterparties'
import { useLoansByCounterparty } from '../../hooks/loans/useLoans'
import { usePageHeader } from '../../hooks/usePageHeader'
import { Button } from '../../components/common/Button'
import { HeaderActions } from '../../components/common/HeaderActions'
import { Table } from '../../components/common/Table'
import LoanStatusBadge from '../../components/loans/LoanStatusBadge'
import EditCounterpartyDialog from '../../components/counterparties/EditCounterpartyDialog'

const SKELETON_COLS = [
  { type: 'text' as const },
  { type: 'text' as const },
  { type: 'text' as const },
  { type: 'text' as const },
  { type: 'badge' as const },
]

export default function CounterpartyDetailPage() {
  const { id } = useParams<{ id: string }>()
  const { t } = useTranslation()
  const navigate = useNavigate()
  const [editOpen, setEditOpen] = useState(false)
  const { counterparty, isLoading: cpLoading } = useCounterparty(id)
  const { loans, isLoading: loansLoading } = useLoansByCounterparty(id)

  usePageHeader({
    breadcrumbs: [
      { label: t('nav.loans'), to: '/loans' },
      { label: counterparty?.name ?? '…' },
    ],
  })

  if (cpLoading) {
    return (
      <div className="space-y-3">
        <div className="h-7 w-56 rounded-lg bg-slate-100 animate-pulse" />
        <div className="h-4 w-40 rounded bg-slate-100 animate-pulse" />
      </div>
    )
  }

  if (!counterparty) return null

  return (
    <div>
      <HeaderActions>
        <Button
          leftIcon={<Pencil size={14} />}
          size="sm"
          variant="outline"
          onClick={() => setEditOpen(true)}
        >
          {t('counterparties.edit.button')}
        </Button>
      </HeaderActions>

      {/* Header */}
      <div className="mb-6">
        <div className="flex items-center gap-2.5 mb-1.5">
          <h1 className="text-xl font-bold text-slate-900">{counterparty.name}</h1>
          <span className="inline-flex items-center px-2 py-0.5 rounded-full text-xs font-medium bg-slate-100 text-slate-500">
            {t(`counterparties.types.${counterparty.type}`)}
          </span>
        </div>

        {(counterparty.email || counterparty.phone) && (
          <div className="flex items-center gap-4 text-sm text-slate-500">
            {counterparty.email && (
              <a
                href={`mailto:${counterparty.email}`}
                className="flex items-center gap-1.5 hover:text-slate-700"
              >
                <Mail size={13} />
                {counterparty.email}
              </a>
            )}
            {counterparty.phone && (
              <a
                href={`tel:${counterparty.phone}`}
                className="flex items-center gap-1.5 hover:text-slate-700"
              >
                <Phone size={13} />
                {counterparty.phone}
              </a>
            )}
          </div>
        )}

        {counterparty.note && (
          <p className="mt-2 text-sm text-slate-400 max-w-prose">{counterparty.note}</p>
        )}
      </div>

      {/* Loans */}
      <h2 className="text-xs font-semibold text-slate-400 uppercase tracking-widest mb-3">
        {t('nav.loans')}
      </h2>

      <Table>
        <Table.Header>
          <Table.HeaderCell>{t('loans.fields.loanType')}</Table.HeaderCell>
          <Table.HeaderCell>{t('loans.fields.loanedAt')}</Table.HeaderCell>
          <Table.HeaderCell>{t('loans.fields.expectedReturnAt')}</Table.HeaderCell>
          <Table.HeaderCell>{t('loans.fields.items')}</Table.HeaderCell>
          <Table.HeaderCell>{t('loans.detail.status')}</Table.HeaderCell>
        </Table.Header>
        <Table.Body>
          {loansLoading && <Table.Skeleton rows={3} cols={SKELETON_COLS} />}

          {!loansLoading && loans.length === 0 && (
            <Table.Empty icon={<Archive size={24} />} text={t('loans.emptyTitle')} colSpan={5} />
          )}

          {!loansLoading && loans.map((loan) => (
            <Table.Row key={loan.id} onClick={() => navigate(`/loans/${loan.id}`)}>
              <Table.Cell>
                <div className="flex items-center gap-1.5 text-sm text-slate-600">
                  {loan.loanType === 'OUTGOING'
                    ? <ArrowUpRight size={13} className="shrink-0" />
                    : <ArrowDownLeft size={13} className="shrink-0" />}
                  {t(`loans.types.${loan.loanType}`)}
                </div>
              </Table.Cell>
              <Table.Cell className="text-slate-600">
                {new Date(loan.loanedAt).toLocaleDateString('cs-CZ')}
              </Table.Cell>
              <Table.Cell className="text-slate-600">
                {loan.expectedReturnAt
                  ? new Date(loan.expectedReturnAt).toLocaleDateString('cs-CZ')
                  : '—'}
              </Table.Cell>
              <Table.Cell className="text-slate-600">{loan.itemCount}</Table.Cell>
              <Table.Cell>
                <LoanStatusBadge status={loan.status} />
              </Table.Cell>
            </Table.Row>
          ))}
        </Table.Body>
      </Table>
      <EditCounterpartyDialog
        open={editOpen}
        onOpenChange={setEditOpen}
        counterparty={counterparty}
      />
    </div>
  )
}
