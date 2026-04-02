import { useRef, useState } from 'react'
import { Download, FileImage, FileText, FileType, Trash2 } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { useDocuments } from '../../../hooks/items/useDocuments'
import { useDocumentMutations } from '../../../hooks/items/useDocumentMutations'
import { useApiError } from '../../../hooks/useApiError'
import { toast } from '../../../hooks/useToast'
import { AlertDialog } from '../../common/AlertDialog'
import { Button } from '../../common/Button'
import UploadDocumentDialog from '../../documents/UploadDocumentDialog'
import type { ItemDocument } from '../../../types/documents'

interface Props {
  itemId: string
}

function formatFileSize(bytes: number): string {
  if (bytes < 1024) return `${bytes} B`
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} kB`
  return `${(bytes / (1024 * 1024)).toFixed(1)} MB`
}

function MimeIcon({ mimeType }: { mimeType: string }) {
  if (mimeType === 'application/pdf') return <FileText size={18} className="text-red-400" />
  if (mimeType.startsWith('image/')) return <FileImage size={18} className="text-blue-400" />
  if (mimeType.includes('word')) return <FileType size={18} className="text-blue-600" />
  return <FileText size={18} className="text-slate-400" />
}

export default function ItemDocumentsTab({ itemId }: Props) {
  const { t, i18n } = useTranslation()
  const uploadInputRef = useRef<HTMLInputElement>(null)
  const [pendingFile, setPendingFile] = useState<File | null>(null)
  const [deleteTarget, setDeleteTarget] = useState<string | null>(null)

  const { getErrorMessage } = useApiError()
  const { documents, isLoading } = useDocuments(itemId)
  const { upload, remove } = useDocumentMutations(itemId)

  function handleFileSelected(e: React.ChangeEvent<HTMLInputElement>) {
    const file = e.target.files?.[0]
    if (file) {
      setPendingFile(file)
      e.target.value = ''
    }
  }

  async function handleUploadConfirm(title: string, note: string) {
    if (!pendingFile) return
    try {
      await upload.mutateAsync({ file: pendingFile, title, note: note || undefined })
      toast({ variant: 'success', description: t('items.documents.uploadSuccess') })
      setPendingFile(null)
    } catch (err) {
      toast({ variant: 'error', description: getErrorMessage(err, 'items.documents.errors') })
    }
  }

  async function handleDelete() {
    if (!deleteTarget) return
    try {
      await remove.mutateAsync(deleteTarget)
      toast({ variant: 'success', description: t('items.documents.deleteSuccess') })
    } finally {
      setDeleteTarget(null)
    }
  }

  if (isLoading) {
    return (
      <div className="space-y-2">
        {Array.from({ length: 3 }).map((_, i) => (
          <div key={i} className="h-14 rounded-lg bg-slate-100 animate-pulse" />
        ))}
      </div>
    )
  }

  return (
    <>
      <input
        ref={uploadInputRef}
        type="file"
        accept=".pdf,.doc,.docx,image/jpeg,image/png"
        className="hidden"
        onChange={handleFileSelected}
      />

      {documents.length === 0 ? (
        <div className="flex flex-col items-center justify-center py-16 border border-dashed border-slate-200 rounded-xl gap-4">
          <FileText size={32} className="text-slate-300" />
          <p className="text-sm text-slate-400">{t('items.documents.empty')}</p>
          <Button variant="secondary" size="sm" onClick={() => uploadInputRef.current?.click()}>
            {t('items.documents.upload')}
          </Button>
        </div>
      ) : (
        <div className="space-y-2">
          <div className="flex justify-end mb-4">
            <Button variant="secondary" size="sm" onClick={() => uploadInputRef.current?.click()}>
              {t('items.documents.upload')}
            </Button>
          </div>

          {documents.map((doc: ItemDocument) => (
            <div
              key={doc.id}
              className="flex items-center gap-3 px-4 py-3 rounded-lg border border-slate-200 hover:border-slate-300 transition-colors"
            >
              <MimeIcon mimeType={doc.mimeType} />

              <div className="flex-1 min-w-0">
                <p className="text-sm font-medium text-slate-900 truncate">{doc.title}</p>
                <p className="text-xs text-slate-400 truncate">
                  {doc.fileName} · {formatFileSize(doc.fileSize)} ·{' '}
                  {new Date(doc.createdAt).toLocaleDateString(i18n.language)}
                </p>
                {doc.note && (
                  <p className="text-xs text-slate-500 mt-0.5 truncate">{doc.note}</p>
                )}
              </div>

              <div className="flex items-center gap-1 shrink-0">
                <button
                  className="p-1.5 text-slate-400 hover:text-slate-600 transition-colors rounded"
                  onClick={() => window.open(doc.fileUrl, '_blank')}
                  title={t('common.download')}
                >
                  <Download size={15} />
                </button>
                <button
                  className="p-1.5 text-slate-400 hover:text-red-500 transition-colors rounded"
                  onClick={() => setDeleteTarget(doc.id)}
                  title={t('common.delete')}
                >
                  <Trash2 size={15} />
                </button>
              </div>
            </div>
          ))}
        </div>
      )}

      <UploadDocumentDialog
        key={pendingFile?.name ?? ''}
        open={!!pendingFile}
        file={pendingFile}
        onConfirm={handleUploadConfirm}
        onCancel={() => setPendingFile(null)}
        isPending={upload.isPending}
      />

      <AlertDialog
        open={!!deleteTarget}
        onOpenChange={(open) => !open && setDeleteTarget(null)}
        title={t('items.documents.delete.title')}
        description={t('items.documents.delete.description')}
        confirmLabel={t('items.documents.delete.confirm')}
        onConfirm={handleDelete}
        isConfirming={remove.isPending}
        variant="destructive"
      />
    </>
  )
}
