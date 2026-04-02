import { useEffect, useMemo, useState } from 'react'
import { useParams, useNavigate } from 'react-router'
import { useForm, Controller } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { useTranslation } from 'react-i18next'
import { Check, Pencil, Trash2 } from 'lucide-react'
import { useCreator } from '../../hooks/creators/useCreators'
import { useCreatorMutations } from '../../hooks/creators/useCreatorMutations'
import { usePageHeader } from '../../hooks/usePageHeader'
import { useApiError } from '../../hooks/useApiError'
import { toast } from '../../hooks/useToast'
import { Button } from '../../components/common/Button'
import { HeaderActions } from '../../components/common/HeaderActions'
import { Input } from '../../components/common/Input'
import { Textarea } from '../../components/common/Textarea'
import { AlertDialog } from '../../components/common/AlertDialog/AlertDialog'
import { creatorSchema, type CreatorFormValues } from '../../schemas/creators.schemas'
import type { CreatorType } from '../../types/creators'
import { CREATOR_TYPE_STYLES } from '../../constants/creators.constants'

function ReadOnlyRow({ label, value }: { label: string; value?: string | null }) {
  return (
    <div className="flex items-center px-4 py-3 bg-white">
      <span className="text-sm text-slate-500 w-1/2 truncate">{label}</span>
      <span className="text-sm font-medium text-slate-900 w-1/2 truncate">
        {value?.trim() ? value : <span className="text-slate-300 font-normal">—</span>}
      </span>
    </div>
  )
}

export default function AuthorDetailPage() {
  const { id } = useParams<{ id: string }>()
  const { t } = useTranslation()
  const navigate = useNavigate()
  const { getErrorMessage } = useApiError()
  const [isEditMode, setIsEditMode] = useState(false)
  const [deleteOpen, setDeleteOpen] = useState(false)

  const { data: creator, isLoading } = useCreator(id)
  const { update, remove } = useCreatorMutations()

  const schema = useMemo(() => creatorSchema(t), [t])

  const {
    register,
    handleSubmit,
    reset,
    watch,
    control,
    formState: { errors, isSubmitting, isDirty },
  } = useForm<CreatorFormValues>({
    resolver: zodResolver(schema),
    shouldFocusError: false,
  })

  const selectedType = watch('type')

  useEffect(() => {
    if (creator) {
      reset({
        type: creator.type,
        firstName: creator.firstName ?? '',
        lastName: creator.lastName ?? '',
        name: creator.name ?? '',
        yearFrom: creator.yearFrom ?? null,
        yearTo: creator.yearTo ?? null,
        country: creator.country ?? '',
        biography: creator.biography ?? '',
      })
    }
  }, [creator, reset])

  usePageHeader({
    breadcrumbs: [
      { label: t('nav.authors'), to: '/authors' },
      { label: creator?.name ?? '…' },
    ],
  })

  function handleEdit() {
    if (!creator) return
    reset({
      type: creator.type,
      firstName: creator.firstName ?? '',
      lastName: creator.lastName ?? '',
      name: creator.name ?? '',
      yearFrom: creator.yearFrom ?? null,
      yearTo: creator.yearTo ?? null,
      country: creator.country ?? '',
      biography: creator.biography ?? '',
    })
    setIsEditMode(true)
  }

  function handleCancel() {
    setIsEditMode(false)
  }

  async function onSubmit(values: CreatorFormValues) {
    if (!id) return
    const isIndividual = values.type === 'INDIVIDUAL'
    try {
      await update.mutateAsync({
        id,
        data: {
          type: values.type,
          firstName: isIndividual ? (values.firstName || null) : null,
          lastName: isIndividual ? (values.lastName || null) : null,
          name: isIndividual ? null : (values.name || null),
          yearFrom: values.yearFrom ?? null,
          yearTo: values.yearTo ?? null,
          country: values.country || null,
          biography: values.biography || null,
        },
      })
      toast({ description: t('creators.edit.successToast'), variant: 'success' })
      setIsEditMode(false)
    } catch (err) {
      toast({ description: getErrorMessage(err, 'creators.errors'), variant: 'error' })
    }
  }

  async function handleDelete() {
    if (!id) return
    try {
      await remove.mutateAsync(id)
      toast({ description: t('creators.delete.successToast'), variant: 'success' })
      navigate('/authors')
    } catch (err) {
      toast({ description: getErrorMessage(err, 'creators.errors'), variant: 'error' })
    }
  }

  if (isLoading) {
    return (
      <div className="space-y-4">
        <div className="h-8 w-56 rounded-lg bg-slate-100 animate-pulse" />
        <div className="h-4 w-32 rounded bg-slate-100 animate-pulse" />
      </div>
    )
  }

  if (!creator) return null

  const yearDisplay =
    creator.yearFrom || creator.yearTo
      ? `${creator.yearFrom ?? '?'} – ${creator.yearTo ?? '?'}`
      : null

  return (
    <div>
      {/* Header */}
      <div className="mb-6">
        <h1 className="text-xl font-bold text-slate-900 mb-2">{creator.name}</h1>
        <span className={`inline-flex items-center px-2 py-0.5 rounded-full text-xs font-medium ${CREATOR_TYPE_STYLES[creator.type]}`}>
          {t(`creators.types.${creator.type}`)}
        </span>
      </div>

      <HeaderActions>
        {isEditMode ? (
          <div className="flex gap-2">
            <Button variant="outline" size="sm" onClick={handleCancel}>
              {t('common.cancel')}
            </Button>
            <Button
              size="sm"
              leftIcon={<Check size={13} />}
              isLoading={isSubmitting}
              disabled={!isDirty}
              onClick={() => void handleSubmit(onSubmit)()}
            >
              {t('creators.edit.save')}
            </Button>
          </div>
        ) : (
          <div className="flex gap-2">
            <Button variant="outline" size="sm" leftIcon={<Pencil size={13} />} onClick={handleEdit}>
              {t('common.edit')}
            </Button>
            <Button
              variant="outline"
              size="sm"
              leftIcon={<Trash2 size={13} />}
              onClick={() => setDeleteOpen(true)}
              className="text-red-500 hover:text-red-700 border-red-200 hover:border-red-300 hover:bg-red-50"
            >
              {t('common.delete')}
            </Button>
          </div>
        )}
      </HeaderActions>

      <div className="space-y-8 max-w-2xl">
        {isEditMode ? (
          /* ── Edit mode ─────────────────────────────────────── */
          <section className="space-y-3">
            <h3 className="text-[10px] font-semibold text-slate-400 uppercase tracking-widest">
              {t('creators.sections.identification')}
            </h3>
            <div className="border border-slate-200 rounded-xl p-4 bg-white space-y-4">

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

              {/* Roky */}
              <div className="grid grid-cols-2 gap-3">
                <Input
                  label={`${t('creators.fields.yearFrom')} ${t('common.optional')}`}
                  placeholder={t('creators.fields.yearFromPlaceholder')}
                  type="number"
                  {...register('yearFrom', { setValueAs: (v: unknown) => v == null || String(v).trim() === '' ? null : parseInt(String(v), 10) })}
                />
                <Input
                  label={`${t('creators.fields.yearTo')} ${t('common.optional')}`}
                  placeholder={t('creators.fields.yearToPlaceholder')}
                  inputMode="numeric"
                  {...register('yearTo', { setValueAs: (v: unknown) => v == null || String(v).trim() === '' ? null : parseInt(String(v), 10) })}
                />
              </div>

              {/* Země */}
              <Input
                label={`${t('creators.fields.country')} ${t('common.optional')}`}
                placeholder={t('creators.fields.countryPlaceholder')}
                {...register('country')}
              />

              {/* Biografie */}
              <Textarea
                label={`${t('creators.fields.biography')} ${t('common.optional')}`}
                placeholder={t('creators.fields.biographyPlaceholder')}
                rows={4}
                {...register('biography')}
              />
            </div>
          </section>
        ) : (
          /* ── View mode ──────────────────────────────────────── */
          <>
            <section className="space-y-3">
              <h3 className="text-[10px] font-semibold text-slate-400 uppercase tracking-widest">
                {t('creators.sections.identification')}
              </h3>
              <div className="divide-y divide-slate-100 border border-slate-200 rounded-xl overflow-hidden">
                <ReadOnlyRow label={t('creators.fields.type')} value={t(`creators.types.${creator.type}`)} />
                {creator.type === 'INDIVIDUAL' ? (
                  <>
                    <ReadOnlyRow label={t('creators.fields.firstName')} value={creator.firstName} />
                    <ReadOnlyRow label={t('creators.fields.lastName')} value={creator.lastName} />
                  </>
                ) : (
                  <ReadOnlyRow label={t('creators.fields.name')} value={creator.name} />
                )}
                <ReadOnlyRow
                  label={creator.type === 'INDIVIDUAL' ? t('creators.fields.years') : t('creators.fields.yearsOrg')}
                  value={yearDisplay}
                />
                <ReadOnlyRow label={t('creators.fields.country')} value={creator.country} />
              </div>
            </section>

            {creator.biography && (
              <section className="space-y-3">
                <h3 className="text-[10px] font-semibold text-slate-400 uppercase tracking-widest">
                  {t('creators.fields.biography')}
                </h3>
                <div className="border border-slate-200 rounded-xl p-4 bg-white">
                  <p className="text-sm text-slate-700 whitespace-pre-wrap leading-relaxed">
                    {creator.biography}
                  </p>
                </div>
              </section>
            )}
          </>
        )}
      </div>

      <AlertDialog
        open={deleteOpen}
        onOpenChange={setDeleteOpen}
        title={t('creators.delete.confirm', { name: creator.name })}
        onConfirm={handleDelete}
        isConfirming={remove.isPending}
        variant="destructive"
      />
    </div>
  )
}
