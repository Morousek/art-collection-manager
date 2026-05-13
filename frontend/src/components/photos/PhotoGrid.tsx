import { useState } from 'react'
import { DragDropProvider } from '@dnd-kit/react'
import type { DragEndEvent } from '@dnd-kit/react'
import { move } from '@dnd-kit/helpers'
import type { ItemPhoto } from '../../types/photos'
import { PhotoCard } from './PhotoCard'
import { PhotoUploadSlot } from './PhotoUploadSlot'
import { PhotoLightbox } from './PhotoLightbox'

interface PhotoGridProps {
  itemId: string
  photos: ItemPhoto[]
  isUploading: boolean
  onUpload: (file: File) => void
  onDelete: (id: string) => void
  onReorder: (photoIds: string[]) => void
}

export function PhotoGrid({ itemId, photos, isUploading, onUpload, onDelete, onReorder }: PhotoGridProps) {
  const [lightboxIndex, setLightboxIndex] = useState<number | null>(null)

  function handleDragEnd(event: Parameters<DragEndEvent>[0]) {
    if (event.canceled) return
    const reordered = move(photos, event)
    if (reordered === photos) return
    onReorder(reordered.map((p) => p.id))
  }

  return (
    <>
      <DragDropProvider onDragEnd={handleDragEnd}>
        <div className="grid grid-cols-2 lg:grid-cols-3 xl:grid-cols-4 2xl:grid-cols-5 gap-3">
          <PhotoUploadSlot onFileSelected={onUpload} isPending={isUploading} />
          {photos.map((photo, index) => (
            <PhotoCard
              key={photo.id}
              photo={photo}
              index={index}
              onDelete={onDelete}
              onOpen={() => setLightboxIndex(index)}
            />
          ))}
        </div>
      </DragDropProvider>

      {lightboxIndex !== null && (
        <PhotoLightbox
          itemId={itemId}
          photos={photos}
          index={lightboxIndex}
          onClose={() => setLightboxIndex(null)}
          onNavigate={setLightboxIndex}
        />
      )}
    </>
  )
}
