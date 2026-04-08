import { useTranslation } from 'react-i18next'
import type { LoanStatus } from '../../types/loans'

interface Props {
  status: LoanStatus
}

const STATUS_STYLES: Record<LoanStatus, string> = {
  ACTIVE:   'bg-emerald-50 text-emerald-700',
  OVERDUE:  'bg-red-50 text-red-700',
  RETURNED: 'bg-slate-100 text-slate-500',
}

export default function LoanStatusBadge({ status }: Props) {
  const { t } = useTranslation()
  return (
    <span className={`inline-flex items-center px-2 py-0.5 rounded-full text-[11px] font-medium ${STATUS_STYLES[status]}`}>
      {t(`loans.status.${status}`)}
    </span>
  )
}
