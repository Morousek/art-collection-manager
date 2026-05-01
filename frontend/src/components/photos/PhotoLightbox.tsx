import { useEffect } from 'react'
import { X, Download, ChevronLeft, ChevronRight } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { photosApi } from '../../api/photos.api'
import type { ItemPhoto } from '../../types/photos'

interface Props {
  itemId: string
  photos: ItemPhoto[]
  index: number
  onClose: () => void
  onNavigate: (index: number) => void
}

export function PhotoLightbox({ itemId, photos, index, onClose, onNavigate }: Props) {
  const { t } = useTranslation()
  const photo = photos[index]

  useEffect(() => {
    function handleKey(e: KeyboardEvent) {
      if (e.key === 'Escape') onClose()
      if (e.key === 'ArrowLeft' && index > 0) onNavigate(index - 1)
      if (e.key === 'ArrowRight' && index < photos.length - 1) onNavigate(index + 1)
    }
    window.addEventListener('keydown', handleKey)
    return () => window.removeEventListener('keydown', handleKey)
  }, [index, photos.length, onClose, onNavigate])

  async function handleDownload() {
    const url = await photosApi.getDownloadUrl(itemId, photo.id)
    window.open(url, '_blank')
  }

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/80"
      onClick={onClose}
    >
      {/* Toolbar */}
      <div className="absolute top-4 right-4 flex items-center gap-2 z-10" onClick={(e) => e.stopPropagation()}>
        <button
          onClick={handleDownload}
          className="flex items-center gap-1.5 text-xs text-white/80 hover:text-white bg-white/10 hover:bg-white/20 transition-colors px-3 py-1.5 rounded-lg"
          title={t('items.photos.download')}
        >
          <Download size={14} />
          {t('items.photos.download')}
        </button>
        <button
          onClick={onClose}
          className="text-white/80 hover:text-white bg-white/10 hover:bg-white/20 transition-colors p-1.5 rounded-lg"
          aria-label={t('common.close')}
        >
          <X size={16} />
        </button>
      </div>

      {/* Prev */}
      {index > 0 && (
        <button
          className="absolute left-4 text-white/80 hover:text-white bg-white/10 hover:bg-white/20 transition-colors p-2 rounded-full"
          onClick={(e) => { e.stopPropagation(); onNavigate(index - 1) }}
          aria-label={t('common.previous')}
        >
          <ChevronLeft size={24} />
        </button>
      )}

      {/* Image */}
      <img
        src={photo.variants.lg}
        alt={photo.originalName}
        className="max-w-[90vw] max-h-[90vh] object-contain rounded-lg shadow-2xl"
        onClick={(e) => e.stopPropagation()}
      />

      {/* Next */}
      {index < photos.length - 1 && (
        <button
          className="absolute right-4 text-white/80 hover:text-white bg-white/10 hover:bg-white/20 transition-colors p-2 rounded-full"
          onClick={(e) => { e.stopPropagation(); onNavigate(index + 1) }}
          aria-label={t('common.next')}
        >
          <ChevronRight size={24} />
        </button>
      )}

      {/* Counter */}
      {photos.length > 1 && (
        <div className="absolute bottom-4 left-1/2 -translate-x-1/2 text-xs text-white/60">
          {index + 1} / {photos.length}
        </div>
      )}
    </div>
  )
}
