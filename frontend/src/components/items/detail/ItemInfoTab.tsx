import { useMemo, useState } from 'react'
import { AlertDialog } from '../../common/AlertDialog'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { useTranslation } from 'react-i18next'
import { useNavigate } from 'react-router'
import { ArrowRightLeft, Check, Pencil, RefreshCw, Trash2 } from 'lucide-react'
import { Button } from '../../common/Button'
import { Input } from '../../common/Input'
import { HeaderActions } from '../../common/HeaderActions'
import ItemAttributeSection from './ItemAttributeSection'
import ItemCreatorsSection from './ItemCreatorsSection'
import TransferItemDialog from './TransferItemDialog'
import { useItemMutations } from '../../../hooks/items/useItemMutations'
import { useApiError } from '../../../hooks/useApiError'
import { useItemErrorToast } from '../../../hooks/items/useItemErrorToast'
import { toast } from '../../../hooks/useToast'
import { itemsApi } from '../../../api/items.api'
import { editItemSchema, type EditItemFormValues } from '../../../schemas/items.schemas'
import type { CollectionAttribute, AttributeSection } from '../../../types/attributes'
import type { ItemResponse } from '../../../types/items'

const SECTION_ORDER: AttributeSection[] = ['GENERAL', 'PARAMETERS', 'CONDITION', 'OTHER']

interface Props {
  item: ItemResponse
  attributes: CollectionAttribute[]
  rootCollectionId?: string
}

export default function ItemInfoTab({ item, attributes, rootCollectionId }: Props) {
  const { t } = useTranslation()
  const navigate = useNavigate()
  const { getErrorMessage } = useApiError()
  const showError = useItemErrorToast(attributes)
  const { update, remove } = useItemMutations()
  const [isEditMode, setIsEditMode] = useState(false)
  const [isSuggesting, setIsSuggesting] = useState(false)
  const [deleteOpen, setDeleteOpen] = useState(false)
  const [transferOpen, setTransferOpen] = useState(false)

  const schema = useMemo(() => editItemSchema(t), [t])
  const {
    register,
    handleSubmit,
    control,
    reset,
    setValue,
    formState: { errors, isSubmitting },
  } = useForm<EditItemFormValues>({
    resolver: zodResolver(schema),
    defaultValues: { name: '', inventoryNumber: '', customValues: {} },
  })

  const grouped = useMemo(
    () =>
      Object.fromEntries(
        SECTION_ORDER.map((s) => [s, attributes.filter((a) => a.section === s)]),
      ) as Record<AttributeSection, CollectionAttribute[]>,
    [attributes],
  )

  function handleEdit() {
    reset({
      name: item.name,
      inventoryNumber: item.inventoryNumber ?? '',
      customValues: item.customValues as Record<string, unknown>,
    })
    setIsEditMode(true)
  }

  function handleCancel() {
    setIsEditMode(false)
  }

  async function handleSuggest() {
    setIsSuggesting(true)
    try {
      const suggested = await itemsApi.suggestInventoryNumber()
      setValue('inventoryNumber', suggested)
    } finally {
      setIsSuggesting(false)
    }
  }

  async function onSubmit(values: EditItemFormValues) {
    try {
      await update.mutateAsync({
        id: item.id,
        data: {
          name: values.name,
          inventoryNumber: values.inventoryNumber || null,
          customValues: values.customValues,
        },
      })
      toast({ description: t('items.edit.successToast'), variant: 'success' })
      setIsEditMode(false)
    } catch (err) {
      showError(err)
    }
  }

  async function handleDelete() {
    try {
      await remove.mutateAsync(item.id)
      toast({ description: t('items.delete.successToast'), variant: 'success' })
      navigate(`/collections/${item.collectionId}`)
    } catch (err) {
      toast({ description: getErrorMessage(err, 'items.errors'), variant: 'error' })
    }
  }

  return (
    <>
      <HeaderActions>
        {isEditMode ? (
          <div className="flex gap-2">
            <Button variant="outline" size="sm" onClick={handleCancel}>
              {t('common.cancel')}
            </Button>
            <Button
              form="edit-item-form"
              type="submit"
              size="sm"
              leftIcon={<Check size={13} />}
              isLoading={isSubmitting}
            >
              {t('items.edit.submit')}
            </Button>
          </div>
        ) : (
          <div className="flex gap-2">
            <Button variant="outline" size="sm" leftIcon={<Pencil size={13} />} onClick={handleEdit}>
              {t('common.edit')}
            </Button>
            {rootCollectionId && (
              <Button
                variant="outline"
                size="sm"
                leftIcon={<ArrowRightLeft size={13} />}
                onClick={() => setTransferOpen(true)}
              >
                {t('items.transfer.button')}
              </Button>
            )}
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
        {isEditMode && (
          <form id="edit-item-form" onSubmit={handleSubmit(onSubmit)}>
            <section className="space-y-3">
              <h3 className="text-[10px] font-semibold text-slate-400 uppercase tracking-widest">
                {t('items.sections.identification')}
              </h3>
              <div className="border border-slate-200 rounded-xl p-4 bg-white space-y-4">
                <Input
                  label={t('items.fields.name')}
                  placeholder={t('items.fields.namePlaceholder')}
                  variant={errors.name ? 'error' : 'default'}
                  helperText={errors.name?.message}
                  autoFocus
                  {...register('name')}
                />
                <div className="flex flex-col gap-1.5">
                  <label className="text-sm font-medium text-slate-700">
                    {t('items.fields.inventoryNumber')}
                  </label>
                  <div className="flex gap-2">
                    <div className="flex-1">
                      <Input
                        placeholder={t('items.fields.inventoryNumberPlaceholder')}
                        {...register('inventoryNumber')}
                      />
                    </div>
                    <Button
                      type="button"
                      variant="outline"
                      size="sm"
                      leftIcon={<RefreshCw size={13} />}
                      isLoading={isSuggesting}
                      onClick={handleSuggest}
                    >
                      {t('items.fields.suggest')}
                    </Button>
                  </div>
                </div>
              </div>
            </section>
          </form>
        )}

        {/* Creators section */}
        <ItemCreatorsSection itemId={item.id} creators={item.creators} />

        {/* Attribute sections grouped by section enum */}
        {SECTION_ORDER.map((section) => (
          <ItemAttributeSection
            key={section}
            title={t(`attributes.sections.${section}`)}
            attributes={grouped[section]}
            customValues={item.customValues}
            isEditMode={isEditMode}
            control={control}
          />
        ))}

        {attributes.length === 0 && (
          <p className="text-sm text-slate-400">{t('items.info.noAttributes')}</p>
        )}
      </div>

      <AlertDialog
        open={deleteOpen}
        onOpenChange={setDeleteOpen}
        title={t('items.delete.confirm')}
        description={t('items.delete.description', { name: item.name })}
        onConfirm={handleDelete}
        isConfirming={remove.isPending}
        variant="destructive"
      />

      {rootCollectionId && (
        <TransferItemDialog
          open={transferOpen}
          onOpenChange={setTransferOpen}
          item={item}
          rootCollectionId={rootCollectionId}
        />
      )}
    </>
  )
}
