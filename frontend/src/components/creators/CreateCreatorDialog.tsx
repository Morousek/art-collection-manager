import { useEffect, useMemo } from 'react'
import { useForm, Controller } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { useTranslation } from 'react-i18next'
import { useNavigate } from 'react-router'
import { Dialog } from 'radix-ui'
import { X } from 'lucide-react'
import { Button } from '../common/Button'
import { Input } from '../common/Input'
import { useCreatorMutations } from '../../hooks/creators/useCreatorMutations'
import { useApiError } from '../../hooks/useApiError'
import { toast } from '../../hooks/useToast'
import { createCreatorSchema, type CreateCreatorFormValues } from '../../schemas/creators.schemas'
import type { CreatorType } from '../../types/creators'

interface Props {
  open: boolean
  onOpenChange: (open: boolean) => void
}

const DEFAULT_VALUES: CreateCreatorFormValues = {
  type: 'INDIVIDUAL',
  firstName: '',
  lastName: '',
  name: '',
}

export default function CreateCreatorDialog({ open, onOpenChange }: Props) {
  const { t } = useTranslation()
  const navigate = useNavigate()
  const { getErrorMessage } = useApiError()
  const { create } = useCreatorMutations()
  const schema = useMemo(() => createCreatorSchema(t), [t])

  const {
    register,
    handleSubmit,
    reset,
    watch,
    control,
    formState: { errors, isSubmitting },
  } = useForm<CreateCreatorFormValues>({
    resolver: zodResolver(schema),
    defaultValues: DEFAULT_VALUES,
  })

  const selectedType = watch('type')

  useEffect(() => {
    if (open) reset(DEFAULT_VALUES)
  }, [open, reset])

  async function onSubmit(values: CreateCreatorFormValues) {
    const isIndividual = values.type === 'INDIVIDUAL'
    try {
      const creator = await create.mutateAsync({
        type: values.type,
        firstName: isIndividual ? (values.firstName || null) : null,
        lastName: isIndividual ? (values.lastName || null) : null,
        name: isIndividual ? null : (values.name || null),
      })
      toast({ description: t('creators.create.successToast'), variant: 'success' })
      onOpenChange(false)
      navigate(`/authors/${creator.id}`)
    } catch (err) {
      toast({ description: getErrorMessage(err, 'creators.errors'), variant: 'error' })
    }
  }

  return (
    <Dialog.Root open={open} onOpenChange={onOpenChange}>
      <Dialog.Portal>
        <Dialog.Overlay className="fixed inset-0 bg-black/40 z-40" />
        <Dialog.Content className="fixed left-1/2 top-1/2 -translate-x-1/2 -translate-y-1/2 z-50 w-full max-w-md bg-white rounded-2xl shadow-xl p-6 focus:outline-none">
          <div className="flex items-center justify-between mb-5">
            <Dialog.Title className="text-base font-semibold text-slate-900">
              {t('creators.create.title')}
            </Dialog.Title>
            <Dialog.Close className="text-slate-400 hover:text-slate-600 cursor-pointer">
              <X size={18} />
            </Dialog.Close>
          </div>

          <form onSubmit={handleSubmit(onSubmit)} className="space-y-4" noValidate>
            {/* Typ */}
            <div>
              <p className="text-sm font-medium text-slate-700 mb-1.5">{t('creators.fields.type')}</p>
              <Controller
                name="type"
                control={control}
                render={({ field }) => (
                  <div className="flex rounded-lg border border-slate-200 overflow-hidden">
                    {(['INDIVIDUAL', 'ORGANIZATION'] as CreatorType[]).map((type) => (
                      <button
                        key={type}
                        type="button"
                        onClick={() => field.onChange(type)}
                        className={`flex-1 py-2 text-sm font-medium transition-colors cursor-pointer ${
                          field.value === type
                            ? 'bg-slate-900 text-white'
                            : 'bg-white text-slate-600 hover:bg-slate-50'
                        }`}
                      >
                        {t(`creators.types.${type}`)}
                      </button>
                    ))}
                  </div>
                )}
              />
            </div>

            {/* Jméno podle typu */}
            {selectedType === 'INDIVIDUAL' ? (
              <div className="grid grid-cols-2 gap-3">
                <Input
                  label={`${t('creators.fields.firstName')} ${t('common.optional')}`}
                  placeholder={t('creators.fields.firstNamePlaceholder')}
                  {...register('firstName')}
                />
                <Input
                  label={t('creators.fields.lastName')}
                  placeholder={t('creators.fields.lastNamePlaceholder')}
                  variant={errors.lastName ? 'error' : 'default'}
                  helperText={errors.lastName?.message}
                  {...register('lastName')}
                />
              </div>
            ) : (
              <Input
                label={t('creators.fields.name')}
                placeholder={t('creators.fields.namePlaceholder')}
                variant={errors.name ? 'error' : 'default'}
                helperText={errors.name?.message}
                {...register('name')}
              />
            )}

            <div className="flex gap-3 pt-2">
              <Button type="button" variant="secondary" size="full" onClick={() => onOpenChange(false)}>
                {t('common.cancel')}
              </Button>
              <Button type="submit" size="full" isLoading={isSubmitting}>
                {isSubmitting ? t('creators.create.submitting') : t('creators.create.submit')}
              </Button>
            </div>
          </form>
        </Dialog.Content>
      </Dialog.Portal>
    </Dialog.Root>
  )
}
