import { ChevronLeft, ChevronRight } from 'lucide-react'
import { useTranslation } from 'react-i18next'

interface Props {
  page: number
  totalPages: number
  totalElements: number
  onPageChange: (page: number) => void
}

export default function Pagination({ page, totalPages, totalElements, onPageChange }: Props) {
  const { t } = useTranslation()

  if (totalPages <= 1) return null

  return (
    <div className="flex items-center justify-between px-1 pt-3">
      <span className="text-xs text-slate-400">
        {t('pagination.total', { count: totalElements })}
      </span>
      <div className="flex items-center gap-1">
        <button
          onClick={() => onPageChange(page - 1)}
          disabled={page === 0}
          className="flex items-center gap-1 px-2.5 py-1.5 text-xs font-medium text-slate-600 rounded-lg border border-slate-200 hover:bg-slate-50 disabled:opacity-40 disabled:cursor-not-allowed transition-colors"
        >
          <ChevronLeft size={13} />
          {t('pagination.prev')}
        </button>
        <span className="px-3 py-1.5 text-xs text-slate-500">
          {page + 1} / {totalPages}
        </span>
        <button
          onClick={() => onPageChange(page + 1)}
          disabled={page >= totalPages - 1}
          className="flex items-center gap-1 px-2.5 py-1.5 text-xs font-medium text-slate-600 rounded-lg border border-slate-200 hover:bg-slate-50 disabled:opacity-40 disabled:cursor-not-allowed transition-colors"
        >
          {t('pagination.next')}
          <ChevronRight size={13} />
        </button>
      </div>
    </div>
  )
}
