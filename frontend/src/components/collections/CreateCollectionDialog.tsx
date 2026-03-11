import { useMemo } from 'react'
import * as Dialog from '@radix-ui/react-dialog'
import * as Select from '@radix-ui/react-select'
import { useForm, Controller } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { useTranslation } from 'react-i18next'
import { X, ChevronDown, Check } from 'lucide-react'
import type { AxiosError } from 'axios'
import { useCreateCollection } from '../../hooks/collections/useCreateCollection'
import { Button } from '../common/Button'
import { Input } from '../common/Input'
import {
  createCollectionSchema,
  COLLECTION_TYPES,
  type CreateCollectionFormValues,
} from '../../schemas/collections.schemas'
import { toast } from '../../hooks/useToast'
import type { CollectionType } from '../../types/collections'
import type { ErrorResponse } from '../../types/auth'

interface Props {
  open: boolean
  onOpenChange: (open: boolean) => void
  parentId?: string
  parentType?: CollectionType
}

export default function CreateCollectionDialog({ open, onOpenChange, parentId, parentType }: Props) {
  const { t } = useTranslation()

  const schema = useMemo(() => createCollectionSchema(t), [t])

  const {
    register,
    handleSubmit,
    control,
    reset,
    formState: { errors },
  } = useForm<CreateCollectionFormValues>({
    resolver: zodResolver(schema),
    defaultValues: parentType ? { type: parentType } : undefined,
  })

  const { mutate, isPending } = useCreateCollection()

  const onSubmit = (data: CreateCollectionFormValues) => {
    mutate(
      {
        name: data.name,
        description: data.description || undefined,
        type: parentType ?? data.type,
        parentId,
      },
      {
        onSuccess: () => {
          toast({ variant: 'success', description: t('collections.create.successToast') })
          reset()
          onOpenChange(false)
        },
        onError: (error) => {
          const code = (error as AxiosError<ErrorResponse>).response?.data?.code
          const message = code
            ? t(`collections.errors.${code}`, { defaultValue: t('common.errors.unknown') })
            : t('common.errors.unknown')
          toast({ variant: 'error', description: message })
        },
      },
    )
  }

  const handleClose = () => {
    reset()
    onOpenChange(false)
  }

  return (
    <Dialog.Root open={open} onOpenChange={onOpenChange}>
      <Dialog.Portal>
        <Dialog.Overlay className="fixed inset-0 bg-black/40 z-40" />
        <Dialog.Content className="fixed top-1/2 left-1/2 -translate-x-1/2 -translate-y-1/2 w-full max-w-md bg-white rounded-xl shadow-xl z-50 p-6 focus:outline-none">
          <div className="flex items-center justify-between mb-6">
            <Dialog.Title className="text-base font-semibold text-slate-900">
              {parentId ? t('collections.create.titleSub') : t('collections.create.title')}
            </Dialog.Title>
            <Dialog.Close
              onClick={handleClose}
              className="text-slate-400 hover:text-slate-600 transition-colors"
            >
              <X size={18} />
            </Dialog.Close>
          </div>

          <form onSubmit={handleSubmit(onSubmit)} className="flex flex-col gap-4" noValidate>
            <Input
              label={t('collections.fields.name')}
              placeholder={t('collections.fields.namePlaceholder')}
              variant={errors.name ? 'error' : 'default'}
              helperText={errors.name?.message}
              {...register('name')}
            />

            {/* Type: show inherited badge when parentType is set, select otherwise */}
            {parentType ? (
              <div className="flex flex-col gap-1.5">
                <label className="text-sm font-medium text-slate-700">
                  {t('collections.fields.type')}
                </label>
                <div className="flex items-center h-10 px-3 rounded-lg border border-slate-200 bg-slate-50">
                  <span className="text-sm text-slate-500">
                    {t(`collections.types.${parentType}`)}
                  </span>
                  <span className="ml-auto text-[10px] font-medium text-slate-400 uppercase tracking-wide">
                    {t('collections.fields.typeInherited')}
                  </span>
                </div>
              </div>
            ) : (
              <div className="flex flex-col gap-1.5">
                <label className="text-sm font-medium text-slate-700">
                  {t('collections.fields.type')}
                </label>
                <Controller
                  control={control}
                  name="type"
                  render={({ field }) => (
                    <Select.Root value={field.value} onValueChange={field.onChange}>
                      <Select.Trigger
                        className={`flex items-center justify-between h-10 px-3 rounded-lg border text-sm transition-colors outline-none focus:ring-2 focus:ring-slate-500 ${
                          errors.type ? 'border-red-400' : 'border-slate-300'
                        } ${field.value ? 'text-slate-900' : 'text-slate-400'}`}
                      >
                        <Select.Value placeholder={t('collections.fields.typePlaceholder')} />
                        <Select.Icon>
                          <ChevronDown size={14} className="text-slate-400" />
                        </Select.Icon>
                      </Select.Trigger>
                      <Select.Portal>
                        <Select.Content
                          position="popper"
                          sideOffset={4}
                          className="bg-white border border-slate-200 rounded-lg shadow-lg z-50 w-[var(--radix-select-trigger-width)] overflow-hidden"
                        >
                          <Select.Viewport className="p-1">
                            {COLLECTION_TYPES.map((type) => (
                              <Select.Item
                                key={type}
                                value={type}
                                className="flex items-center justify-between h-9 px-3 text-sm rounded-md cursor-pointer outline-none data-[highlighted]:bg-slate-100 text-slate-700"
                              >
                                <Select.ItemText>
                                  {t(`collections.types.${type}`)}
                                </Select.ItemText>
                                <Select.ItemIndicator>
                                  <Check size={14} className="text-slate-900" />
                                </Select.ItemIndicator>
                              </Select.Item>
                            ))}
                          </Select.Viewport>
                        </Select.Content>
                      </Select.Portal>
                    </Select.Root>
                  )}
                />
                {errors.type && (
                  <p className="text-xs text-red-500">{errors.type.message}</p>
                )}
              </div>
            )}

            {/* Description */}
            <div className="flex flex-col gap-1.5">
              <label className="text-sm font-medium text-slate-700">
                {t('collections.fields.description')}
                <span className="ml-1 text-xs font-normal text-slate-400">
                  {t('common.optional')}
                </span>
              </label>
              <textarea
                placeholder={t('collections.fields.descriptionPlaceholder')}
                rows={3}
                className="px-3 py-2 text-sm border border-slate-300 rounded-lg outline-none focus:ring-2 focus:ring-slate-500 resize-none placeholder:text-slate-400 text-slate-900"
                {...register('description')}
              />
            </div>

            <div className="flex gap-3 mt-2">
              <Button type="button" variant="secondary" size="full" onClick={handleClose}>
                {t('common.cancel')}
              </Button>
              <Button type="submit" size="full" isLoading={isPending}>
                {isPending ? t('collections.create.submitting') : t('collections.create.submit')}
              </Button>
            </div>
          </form>
        </Dialog.Content>
      </Dialog.Portal>
    </Dialog.Root>
  )
}
