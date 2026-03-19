import { useRef } from 'react'
import { AspectRatio } from 'radix-ui'
import { Loader2, Plus } from 'lucide-react'
import { useTranslation } from 'react-i18next'

interface PhotoUploadSlotProps {
  onFileSelected: (file: File) => void
  isPending?: boolean
}

export function PhotoUploadSlot({ onFileSelected, isPending = false }: PhotoUploadSlotProps) {
  const { t } = useTranslation()
  const inputRef = useRef<HTMLInputElement>(null)

  function handleClick() {
    if (!isPending) inputRef.current?.click()
  }

  function handleChange(e: React.ChangeEvent<HTMLInputElement>) {
    const file = e.target.files?.[0]
    if (file) {
      onFileSelected(file)
      e.target.value = ''
    }
  }

  return (
    <div
      className={`rounded-lg border-2 border-dashed transition-colors ${
        isPending
          ? 'border-slate-200 cursor-not-allowed'
          : 'border-slate-300 hover:border-slate-400 cursor-pointer'
      }`}
      onClick={handleClick}
    >
      <input
        ref={inputRef}
        type="file"
        accept="image/jpeg,image/png,image/webp"
        className="hidden"
        onChange={handleChange}
        disabled={isPending}
      />
      <AspectRatio.Root ratio={4 / 3}>
        <div className="flex flex-col items-center justify-center w-full h-full gap-1.5">
          {isPending ? (
            <Loader2 size={20} className="text-slate-400 animate-spin" />
          ) : (
            <>
              <Plus size={20} className="text-slate-400" />
              <span className="text-xs text-slate-400">{t('items.photos.upload')}</span>
            </>
          )}
        </div>
      </AspectRatio.Root>
    </div>
  )
}
