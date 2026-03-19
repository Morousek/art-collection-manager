import { useRef, useState } from 'react'
import { Camera } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { usePhotos } from '../../../hooks/items/usePhotos'
import { usePhotoMutations } from '../../../hooks/items/usePhotoMutations'
import { toast } from '../../../hooks/useToast'
import { AlertDialog } from '../../common/AlertDialog'
import { Button } from '../../common/Button'
import { PhotoGrid } from '../../photos/PhotoGrid'

interface ItemPhotosTabProps {
  itemId: string
}

export default function ItemPhotosTab({ itemId }: ItemPhotosTabProps) {
  const { t } = useTranslation()
  const uploadInputRef = useRef<HTMLInputElement>(null)
  const [deleteTarget, setDeleteTarget] = useState<string | null>(null)

  const { photos, isLoading } = usePhotos(itemId)
  const { upload, remove, reorder } = usePhotoMutations(itemId)

  async function handleUpload(file: File) {
    try {
      await upload.mutateAsync(file)
      toast({ variant: 'success', description: t('items.photos.uploadSuccess') })
    } catch (err: unknown) {
      const code = (err as { response?: { data?: { code?: string } } })?.response?.data?.code
      const messageKey = `items.photos.errors.${code}`
      const message = t(messageKey, { defaultValue: t('items.photos.errors.UNKNOWN') })
      toast({ variant: 'error', description: message })
    }
  }

  async function handleDelete() {
    if (!deleteTarget) return
    try {
      await remove.mutateAsync(deleteTarget)
      toast({ variant: 'success', description: t('items.photos.deleteSuccess') })
    } finally {
      setDeleteTarget(null)
    }
  }

  function handleReorder(photoIds: string[]) {
    reorder.mutate(photoIds)
  }

  if (isLoading) {
    return (
      <div className="grid grid-cols-3 gap-3">
        {Array.from({ length: 3 }).map((_, i) => (
          <div key={i} className="aspect-[4/3] rounded-lg bg-slate-100 animate-pulse" />
        ))}
      </div>
    )
  }

  return (
    <>
      {photos.length === 0 ? (
        <div className="flex flex-col items-center justify-center py-16 border border-dashed border-slate-200 rounded-xl gap-4">
          <Camera size={32} className="text-slate-300" />
          <p className="text-sm text-slate-400">{t('items.photos.empty')}</p>
          <input
            ref={uploadInputRef}
            type="file"
            accept="image/jpeg,image/png,image/webp"
            className="hidden"
            onChange={(e) => {
              const file = e.target.files?.[0]
              if (file) {
                handleUpload(file)
                e.target.value = ''
              }
            }}
          />
          <Button
            variant="secondary"
            size="sm"
            isLoading={upload.isPending}
            onClick={() => uploadInputRef.current?.click()}
          >
            {t('items.photos.upload')}
          </Button>
        </div>
      ) : (
        <PhotoGrid
          photos={photos}
          isUploading={upload.isPending}
          onUpload={handleUpload}
          onDelete={setDeleteTarget}
          onReorder={handleReorder}
        />
      )}

      <AlertDialog
        open={!!deleteTarget}
        onOpenChange={(open) => !open && setDeleteTarget(null)}
        title={t('items.photos.delete.title')}
        description={t('items.photos.delete.description')}
        confirmLabel={t('items.photos.delete.confirm')}
        onConfirm={handleDelete}
        isConfirming={remove.isPending}
        variant="destructive"
      />
    </>
  )
}
