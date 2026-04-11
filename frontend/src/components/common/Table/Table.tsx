import { Skeleton } from '../Skeleton'
import type {
  TableProps,
  TableHeaderCellProps,
  TableRowProps,
  TableCellProps,
  TableEmptyProps,
  TableSkeletonProps,
} from './Table.types'

// ── Styles ────────────────────────────────────────────────────────────────────

const styles = {
  wrapper:      'border border-slate-200 rounded-xl overflow-hidden bg-white',
  headerRow:    'border-b border-slate-200',
  headerCell:   'text-left px-4 py-2.5 text-[11px] font-semibold text-slate-400 uppercase tracking-wide',
  body:         'divide-y divide-slate-100',
  rowClickable: 'hover:bg-slate-50 cursor-pointer group transition-colors',
  rowStatic:    'group',
  cell:         'px-4 py-3',
} as const

// ── Sub-components ────────────────────────────────────────────────────────────

function TableHeader({ children }: TableProps) {
  return (
    <thead>
      <tr className={styles.headerRow}>{children}</tr>
    </thead>
  )
}

function TableHeaderCell({ children, className }: TableHeaderCellProps) {
  return <th className={[styles.headerCell, className].filter(Boolean).join(' ')}>{children}</th>
}

function TableBody({ children }: TableProps) {
  return <tbody className={styles.body}>{children}</tbody>
}

function TableRow({ children, onClick }: TableRowProps) {
  return (
    <tr onClick={onClick} className={onClick ? styles.rowClickable : styles.rowStatic}>
      {children}
    </tr>
  )
}

function TableCell({ children, className }: TableCellProps) {
  return <td className={[styles.cell, className].filter(Boolean).join(' ')}>{children}</td>
}

function TableEmpty({ icon, text, colSpan }: TableEmptyProps) {
  return (
    <tr>
      <td colSpan={colSpan}>
        <div className="flex flex-col items-center justify-center py-16 gap-2">
          <span className="text-slate-300">{icon}</span>
          <p className="text-sm text-slate-400">{text}</p>
        </div>
      </td>
    </tr>
  )
}

function TableSkeleton({ rows, cols }: TableSkeletonProps) {
  return (
    <>
      {Array.from({ length: rows }).map((_, rowIdx) => (
        <tr key={rowIdx}>
          {cols.map((col, colIdx) => (
            <td key={colIdx} className={styles.cell}>
              {col.type === 'square' && <Skeleton width="w-9" height="h-9" rounded="rounded-md" />}
              {col.type === 'badge'  && <Skeleton width="w-20" height="h-5" rounded="rounded-full" />}
              {col.type === 'action' && null}
              {(!col.type || col.type === 'text') && (
                <Skeleton height="h-3.5" style={{ width: `${50 + (rowIdx % 3) * 15}%` }} />
              )}
            </td>
          ))}
        </tr>
      ))}
    </>
  )
}

// ── Root ──────────────────────────────────────────────────────────────────────

export function Table({ children }: TableProps) {
  return (
    <div className={styles.wrapper}>
      <table className="w-full text-sm">{children}</table>
    </div>
  )
}

Table.Header     = TableHeader
Table.HeaderCell = TableHeaderCell
Table.Body       = TableBody
Table.Row        = TableRow
Table.Cell       = TableCell
Table.Empty      = TableEmpty
Table.Skeleton   = TableSkeleton
