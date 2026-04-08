import { useTranslation } from 'react-i18next'
import { Link, useNavigate } from 'react-router'
import { Archive, ArrowUpRight } from 'lucide-react'
import { useLoansByItem } from '../../../hooks/loans/useLoans'
import { Table } from '../../common/Table'

interface Props {
  itemId: string
}

export default function ItemLoansTab({ itemId }: Props) {
  const { t } = useTranslation()
  const navigate = useNavigate()
  const { loans, isLoading } = useLoansByItem(itemId)

  const activeLoan = loans.find((l) => l.loanType === 'OUTGOING' && !l.itemReturnedAt)

  return (
    <div className="space-y-4">
      {activeLoan && (
        <Link
          to={`/loans/${activeLoan.id}`}
          className="flex items-center justify-between p-4 bg-amber-50 border border-amber-200 rounded-xl hover:bg-amber-100 transition-colors"
        >
          <div className="flex items-center gap-3">
            <ArrowUpRight size={18} className="text-amber-600 shrink-0" />
            <div>
              <p className="text-sm font-semibold text-amber-900">
                {t('loans.types.OUTGOING')} — {activeLoan.counterparty.name}
              </p>
              <p className="text-xs text-amber-700">
                {t('loans.fields.loanedAt')}: {new Date(activeLoan.loanedAt).toLocaleDateString('cs-CZ')}
                {activeLoan.expectedReturnAt && (
                  <> · {t('loans.fields.expectedReturnAt')}: {new Date(activeLoan.expectedReturnAt).toLocaleDateString('cs-CZ')}</>
                )}
              </p>
            </div>
          </div>
          <span className="inline-flex items-center px-2 py-0.5 rounded-full text-[11px] font-medium bg-amber-100 text-amber-700">
            {t('loans.status.ACTIVE')}
          </span>
        </Link>
      )}

      <Table>
        <Table.Header>
          <Table.HeaderCell>{t('loans.fields.loanType')}</Table.HeaderCell>
          <Table.HeaderCell>{t('loans.fields.counterparty')}</Table.HeaderCell>
          <Table.HeaderCell>{t('loans.fields.loanedAt')}</Table.HeaderCell>
          <Table.HeaderCell>{t('loans.detail.itemReturned')}</Table.HeaderCell>
        </Table.Header>
        <Table.Body>
          {isLoading && (
            <Table.Skeleton
              rows={3}
              cols={[
                { type: 'text' },
                { type: 'text' },
                { type: 'text' },
                { type: 'badge' },
              ]}
            />
          )}

          {!isLoading && loans.length === 0 && (
            <Table.Empty icon={<Archive size={24} />} text={t('loans.emptyTitle')} colSpan={4} />
          )}

          {!isLoading && loans.map((loan) => (
            <Table.Row key={loan.id} onClick={() => navigate(`/loans/${loan.id}`)}>
              <Table.Cell>
                <span className="text-xs text-slate-500">
                  {t(`loans.types.${loan.loanType}`)}
                </span>
              </Table.Cell>
              <Table.Cell>
                <div className="font-medium text-slate-900">{loan.counterparty.name}</div>
                <div className="text-xs text-slate-400">
                  {new Date(loan.loanedAt).toLocaleDateString('cs-CZ')}
                </div>
              </Table.Cell>
              <Table.Cell className="text-slate-500">
                {loan.expectedReturnAt
                  ? new Date(loan.expectedReturnAt).toLocaleDateString('cs-CZ')
                  : '—'}
              </Table.Cell>
              <Table.Cell>
                {loan.itemReturnedAt ? (
                  <div className="flex items-center gap-2">
                    <span className="inline-flex items-center px-2 py-0.5 rounded-full text-[11px] font-medium bg-slate-100 text-slate-500">
                      {t('loans.status.RETURNED')}
                    </span>
                    <span className="text-xs text-slate-400">
                      {new Date(loan.itemReturnedAt).toLocaleDateString('cs-CZ')}
                    </span>
                  </div>
                ) : (
                  <span className="inline-flex items-center px-2 py-0.5 rounded-full text-[11px] font-medium bg-emerald-50 text-emerald-700">
                    {t('loans.status.ACTIVE')}
                  </span>
                )}
              </Table.Cell>
            </Table.Row>
          ))}
        </Table.Body>
      </Table>
    </div>
  )
}
