import { AspectRatio, Tooltip } from 'radix-ui'
import { GripVertical, Trash2 } from 'lucide-react'
import { useSortable } from '@dnd-kit/react/sortable'
import { useTranslation } from 'react-i18next'
import type { ItemPhoto } from '../../types/photos'

interface PhotoCardProps {
  photo: ItemPhoto
  index: number
  onDelete: (id: string) => void
  onOpen: () => void
}

export function PhotoCard({ photo, index, onDelete, onOpen }: PhotoCardProps) {
  const { t } = useTranslation()
  const { ref, handleRef, isDragging } = useSortable({ id: photo.id, index })

  return (
    <div
      ref={ref}
      className={`group relative rounded-lg overflow-hidden border border-slate-200 cursor-pointer ${isDragging ? 'opacity-50 shadow-lg' : ''}`}
      onClick={onOpen}
    >
      <AspectRatio.Root ratio={4 / 3}>
        <img
          src={photo.variants.md}
          alt={photo.originalName}
          className="w-full h-full object-cover"
          draggable={false}
        />

        {/* Hover overlay */}
        <div className="absolute inset-0 opacity-0 group-hover:opacity-100 transition-opacity bg-slate-900/50">
          {/* Drag handle */}
          <Tooltip.Provider>
            <Tooltip.Root>
              <Tooltip.Trigger asChild>
                <button
                  ref={handleRef}
                  className="absolute top-2 left-2 text-white cursor-grab active:cursor-grabbing p-0.5"
                >
                  <GripVertical size={16} />
                </button>
              </Tooltip.Trigger>
              <Tooltip.Portal>
                <Tooltip.Content
                  className="bg-slate-900 text-white text-xs px-2 py-1 rounded"
                  sideOffset={4}
                >
                  {t('items.photos.drag')}
                </Tooltip.Content>
              </Tooltip.Portal>
            </Tooltip.Root>

            {/* Delete button */}
            <Tooltip.Root>
              <Tooltip.Trigger asChild>
                <button
                  className="absolute top-2 right-2 text-red-400 hover:text-red-300 transition-colors p-0.5"
                  onClick={(e) => { e.stopPropagation(); onDelete(photo.id) }}
                >
                  <Trash2 size={16} />
                </button>
              </Tooltip.Trigger>
              <Tooltip.Portal>
                <Tooltip.Content
                  className="bg-slate-900 text-white text-xs px-2 py-1 rounded"
                  sideOffset={4}
                >
                  {t('common.delete')}
                </Tooltip.Content>
              </Tooltip.Portal>
            </Tooltip.Root>
          </Tooltip.Provider>
        </div>

        {/* Main photo badge — index 0 = first in position-ordered array = main */}
        {index === 0 && (
          <span className="absolute bottom-2 left-2 text-[10px] font-semibold bg-slate-900 text-white px-1.5 py-0.5 rounded">
            {t('items.photos.mainPhoto')}
          </span>
        )}
      </AspectRatio.Root>
    </div>
  )
}
