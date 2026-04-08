import { useState } from 'react'
import { useNavigate, Link } from 'react-router'
import { useTranslation } from 'react-i18next'
import { Plus, Archive, ArrowUpRight, ArrowDownLeft } from 'lucide-react'
import { useLoans } from '../../hooks/loans/useLoans'
import { usePageHeader } from '../../hooks/usePageHeader'
import { Button } from '../../components/common/Button'
import { HeaderActions } from '../../components/common/HeaderActions'
import { Table } from '../../components/common/Table'
import Pagination from '../../components/common/Pagination'
import CreateLoanDialog from '../../components/loans/CreateLoanDialog'
import LoanStatusBadge from '../../components/loans/LoanStatusBadge'
import type { LoanType, LoanStatus } from '../../types/loans'

type StatusFilter = LoanStatus | 'ALL'

const STATUS_FILTERS: StatusFilter[] = ['ALL', 'ACTIVE', 'OVERDUE', 'RETURNED']

const SKELETON_COLS = [
  { type: 'text' as const },
  { type: 'text' as const },
  { type: 'text' as const },
  { type: 'text' as const },
  { type: 'badge' as const },
]

export default function LoansPage() {
  const { t } = useTranslation()
  const navigate = useNavigate()
  const [dialogOpen, setDialogOpen] = useState(false)
  const [loanType, setLoanType] = useState<LoanType>('OUTGOING')
  const [statusFilter, setStatusFilter] = useState<StatusFilter>('ALL')
  const [page, setPage] = useState(0)

  usePageHeader({ breadcrumbs: [{ label: t('nav.loans') }] })

  const { data, isLoading } = useLoans({
    page,
    size: 20,
    loanType,
    status: statusFilter === 'ALL' ? undefined : statusFilter,
  })
  const loans = data?.content ?? []

  function handleTabChange(type: LoanType) {
    setLoanType(type)
    setStatusFilter('ALL')
    setPage(0)
  }

  return (
    <div>
      <HeaderActions>
        <Button leftIcon={<Plus size={14} />} size="sm" onClick={() => setDialogOpen(true)}>
          {t('loans.new')}
        </Button>
      </HeaderActions>

      {/* Tabs */}
      <div className="flex gap-1 border-b border-slate-200 mb-4">
        {(['OUTGOING', 'INCOMING'] as LoanType[]).map((type) => (
          <button
            key={type}
            onClick={() => handleTabChange(type)}
            className={`flex items-center gap-1.5 px-4 py-2 text-sm font-medium border-b-2 -mb-px transition-colors cursor-pointer outline-none ${
              loanType === type
                ? 'border-slate-900 text-slate-900'
                : 'border-transparent text-slate-500 hover:text-slate-700'
            }`}
          >
            {type === 'OUTGOING' ? <ArrowUpRight size={14} /> : <ArrowDownLeft size={14} />}
            {t(`loans.types.${type}`)}
          </button>
        ))}
      </div>

      {/* Status filter */}
      <div className="flex gap-2 mb-5">
        {STATUS_FILTERS.map((s) => (
          <button
            key={s}
            onClick={() => { setStatusFilter(s); setPage(0) }}
            className={`px-3 py-1 rounded-full text-xs font-medium transition-colors ${
              statusFilter === s
                ? 'bg-slate-900 text-white'
                : 'bg-slate-100 text-slate-600 hover:bg-slate-200'
            }`}
          >
            {s === 'ALL' ? t('loans.filter.all') : t(`loans.filter.${s.toLowerCase()}`)}
          </button>
        ))}
      </div>

      <Table>
        <Table.Header>
          <Table.HeaderCell>{t('loans.fields.counterparty')}</Table.HeaderCell>
          <Table.HeaderCell>{t('loans.fields.items')}</Table.HeaderCell>
          <Table.HeaderCell>{t('loans.fields.loanedAt')}</Table.HeaderCell>
          <Table.HeaderCell>{t('loans.fields.expectedReturnAt')}</Table.HeaderCell>
          <Table.HeaderCell>{t('loans.detail.status')}</Table.HeaderCell>
        </Table.Header>
        <Table.Body>
          {isLoading && <Table.Skeleton rows={5} cols={SKELETON_COLS} />}

          {!isLoading && loans.length === 0 && (
            <Table.Empty
              icon={<Archive size={28} />}
              text={t('loans.emptyTitle')}
              colSpan={5}
            />
          )}

          {!isLoading && loans.map((loan) => (
            <Table.Row key={loan.id} onClick={() => navigate(`/loans/${loan.id}`)}>
              <Table.Cell>
                <Link
                  to={`/counterparties/${loan.counterparty.id}`}
                  onClick={(e) => e.stopPropagation()}
                  className="font-medium text-slate-900 hover:text-slate-600 hover:underline"
                >
                  {loan.counterparty.name}
                </Link>
                <div className="text-xs text-slate-400">
                  {t(`counterparties.types.${loan.counterparty.type}`)}
                </div>
              </Table.Cell>
              <Table.Cell className="text-slate-600">
                {loan.itemCount}
              </Table.Cell>
              <Table.Cell className="text-slate-600">
                {new Date(loan.loanedAt).toLocaleDateString('cs-CZ')}
              </Table.Cell>
              <Table.Cell className="text-slate-600">
                {loan.expectedReturnAt
                  ? new Date(loan.expectedReturnAt).toLocaleDateString('cs-CZ')
                  : '—'}
              </Table.Cell>
              <Table.Cell>
                <LoanStatusBadge status={loan.status} />
              </Table.Cell>
            </Table.Row>
          ))}
        </Table.Body>
      </Table>

      {data && (
        <Pagination
          page={data.page}
          totalPages={data.totalPages}
          totalElements={data.totalElements}
          onPageChange={setPage}
        />
      )}

      <CreateLoanDialog open={dialogOpen} onOpenChange={setDialogOpen} />
    </div>
  )
}
