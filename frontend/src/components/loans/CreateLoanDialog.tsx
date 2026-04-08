import { useState } from 'react'
import { useTranslation } from 'react-i18next'
import { Dialog } from 'radix-ui'
import { X, Search, Plus } from 'lucide-react'
import { Button } from '../common/Button'
import { Input } from '../common/Input'
import { Textarea } from '../common/Textarea'
import { useDebounce } from '../../hooks/useDebounce'
import { useCounterpartySuggest } from '../../hooks/counterparties/useCounterparties'
import { useItemSuggest } from '../../hooks/items/useItems'
import { useLoanMutations } from '../../hooks/loans/useLoanMutations'
import { useApiError } from '../../hooks/useApiError'
import { toast } from '../../hooks/useToast'
import CreateCounterpartyDialog from './CreateCounterpartyDialog'
import type { LoanType } from '../../types/loans'
import type { CounterpartySummaryResponse } from '../../types/counterparties'
import type { ItemSuggestResponse } from '../../types/items'

interface Props {
  open: boolean
  onOpenChange: (open: boolean) => void
}

interface SelectedItem {
  id: string
  name: string
  collectionName: string
}

// Inner form — unmounts on close, so state resets naturally without useEffect
function CreateLoanForm({ onClose }: { onClose: () => void }) {
  const { t } = useTranslation()
  const { getErrorMessage } = useApiError()
  const { create } = useLoanMutations()

  const [loanType, setLoanType] = useState<LoanType>('OUTGOING')
  const [counterpartySearch, setCounterpartySearch] = useState('')
  const [selectedCounterparty, setSelectedCounterparty] = useState<CounterpartySummaryResponse | null>(null)
  const [itemSearch, setItemSearch] = useState('')
  const [selectedItems, setSelectedItems] = useState<SelectedItem[]>([])
  const [loanedAt, setLoanedAt] = useState('')
  const [expectedReturnAt, setExpectedReturnAt] = useState('')
  const [purpose, setPurpose] = useState('')
  const [notes, setNotes] = useState('')
  const [isSubmitting, setIsSubmitting] = useState(false)
  const [createCounterpartyOpen, setCreateCounterpartyOpen] = useState(false)

  const debouncedCounterpartySearch = useDebounce(counterpartySearch, 300)
  const debouncedItemSearch = useDebounce(itemSearch, 300)

  const { suggestions: counterpartySuggestions } = useCounterpartySuggest(debouncedCounterpartySearch)
  const { data: itemSuggestions = [] } = useItemSuggest(debouncedItemSearch)

  const selectedItemIds = new Set(selectedItems.map((i) => i.id))
  const filteredItems = itemSuggestions.filter((i: ItemSuggestResponse) => !selectedItemIds.has(i.id))

  function selectCounterparty(cp: CounterpartySummaryResponse) {
    setSelectedCounterparty(cp)
    setCounterpartySearch('')
  }

  function handleCounterpartyCreated(cp: CounterpartySummaryResponse) {
    setSelectedCounterparty(cp)
    setCounterpartySearch('')
  }

  function addItem(item: ItemSuggestResponse) {
    setSelectedItems((prev) => [...prev, { id: item.id, name: item.name, collectionName: item.collectionName }])
    setItemSearch('')
  }

  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault()
    if (!selectedCounterparty || selectedItems.length === 0 || !loanedAt) return

    setIsSubmitting(true)
    try {
      await create.mutateAsync({
        counterpartyId: selectedCounterparty.id,
        loanType,
        loanedAt,
        expectedReturnAt: expectedReturnAt || null,
        purpose: purpose || null,
        notes: notes || null,
        items: selectedItems.map((i) => ({ itemId: i.id })),
      })
      toast({ description: t('loans.create.successToast'), variant: 'success' })
      onClose()
    } catch (err) {
      toast({ description: getErrorMessage(err, 'loans.errors'), variant: 'error' })
    } finally {
      setIsSubmitting(false)
    }
  }

  const showCounterpartyDropdown = debouncedCounterpartySearch.length >= 2 && !selectedCounterparty

  return (
    <form onSubmit={handleSubmit} className="space-y-5" noValidate>
      {/* Loan type */}
      <div>
        <label className="block text-xs font-medium text-slate-700 mb-1.5">
          {t('loans.fields.loanType')}
        </label>
        <div className="flex gap-2">
          {(['OUTGOING', 'INCOMING'] as LoanType[]).map((type) => (
            <button
              key={type}
              type="button"
              onClick={() => setLoanType(type)}
              className={`flex-1 py-2 px-3 rounded-lg text-sm font-medium border transition-colors ${
                loanType === type
                  ? 'bg-slate-900 text-white border-slate-900'
                  : 'bg-white text-slate-600 border-slate-200 hover:border-slate-300'
              }`}
            >
              {t(`loans.types.${type}`)}
            </button>
          ))}
        </div>
      </div>

      {/* Counterparty */}
      <div>
        <label className="block text-xs font-medium text-slate-700 mb-1.5">
          {t('loans.fields.counterparty')} <span className="text-red-500">*</span>
        </label>

        {selectedCounterparty ? (
          <div className="flex items-center justify-between px-3 py-2 border border-slate-200 rounded-lg bg-slate-50">
            <div>
              <span className="text-sm font-medium text-slate-900">{selectedCounterparty.name}</span>
              <span className="ml-2 text-xs text-slate-400">
                {t(`counterparties.types.${selectedCounterparty.type}`)}
              </span>
            </div>
            <button
              type="button"
              onClick={() => setSelectedCounterparty(null)}
              className="text-slate-400 hover:text-slate-600"
            >
              <X size={14} />
            </button>
          </div>
        ) : (
          <div className="relative">
            <Input
              value={counterpartySearch}
              onChange={(e) => setCounterpartySearch(e.target.value)}
              placeholder={t('loans.fields.counterpartyPlaceholder')}
              leftIcon={<Search size={14} />}
            />
            {showCounterpartyDropdown && (
              <div className="absolute top-full mt-1 left-0 right-0 bg-white border border-slate-200 rounded-xl shadow-lg z-10 overflow-hidden">
                {counterpartySuggestions.map((cp) => (
                  <button
                    key={cp.id}
                    type="button"
                    onClick={() => selectCounterparty(cp)}
                    className="w-full flex items-center gap-2 px-3 py-2.5 hover:bg-slate-50 text-left"
                  >
                    <span className="text-sm font-medium text-slate-900">{cp.name}</span>
                    <span className="text-xs text-slate-400">{t(`counterparties.types.${cp.type}`)}</span>
                  </button>
                ))}
                <button
                  type="button"
                  onClick={() => setCreateCounterpartyOpen(true)}
                  className="w-full flex items-center gap-2 px-3 py-2.5 hover:bg-slate-50 text-left border-t border-slate-100 text-sm text-slate-600"
                >
                  <Plus size={14} />
                  {t('loans.create.createCounterparty', { name: counterpartySearch })}
                </button>
              </div>
            )}
          </div>
        )}
      </div>

      {/* Dates */}
      <div className="grid grid-cols-2 gap-3">
        <Input
          label={`${t('loans.fields.loanedAt')} *`}
          type="date"
          value={loanedAt}
          onChange={(e) => setLoanedAt(e.target.value)}
        />
        <Input
          label={t('loans.fields.expectedReturnAt')}
          type="date"
          value={expectedReturnAt}
          onChange={(e) => setExpectedReturnAt(e.target.value)}
        />
      </div>

      {/* Items */}
      <div>
        <label className="block text-xs font-medium text-slate-700 mb-1.5">
          {t('loans.fields.items')} <span className="text-red-500">*</span>
        </label>

        {selectedItems.length > 0 && (
          <div className="border border-slate-200 rounded-xl divide-y divide-slate-100 mb-2 overflow-hidden">
            {selectedItems.map((item) => (
              <div key={item.id} className="flex items-center justify-between px-3 py-2">
                <div>
                  <span className="text-sm font-medium text-slate-900">{item.name}</span>
                  <span className="text-xs text-slate-400 ml-2">{item.collectionName}</span>
                </div>
                <button
                  type="button"
                  onClick={() => setSelectedItems((prev) => prev.filter((i) => i.id !== item.id))}
                  className="text-slate-300 hover:text-red-500 transition-colors"
                >
                  <X size={14} />
                </button>
              </div>
            ))}
          </div>
        )}

        <div className="relative">
          <Input
            value={itemSearch}
            onChange={(e) => setItemSearch(e.target.value)}
            placeholder={t('loans.fields.itemsPlaceholder')}
            leftIcon={<Search size={14} />}
          />
          {debouncedItemSearch.length >= 2 && (
            <div className="absolute top-full mt-1 left-0 right-0 bg-white border border-slate-200 rounded-xl shadow-lg z-10 overflow-hidden max-h-48 overflow-y-auto">
              {filteredItems.length === 0 && (
                <p className="text-sm text-slate-400 text-center py-4">
                  {t('loans.create.noItemResults')}
                </p>
              )}
              {filteredItems.map((item: ItemSuggestResponse) => (
                <button
                  key={item.id}
                  type="button"
                  onClick={() => addItem(item)}
                  className="w-full flex items-center gap-2 px-3 py-2.5 hover:bg-slate-50 text-left"
                >
                  <div>
                    <p className="text-sm font-medium text-slate-900">{item.name}</p>
                    <p className="text-xs text-slate-400">{item.collectionName}</p>
                  </div>
                </button>
              ))}
            </div>
          )}
        </div>
      </div>

      {/* Purpose */}
      <Input
        label={t('loans.fields.purpose')}
        placeholder={t('loans.fields.purposePlaceholder')}
        value={purpose}
        onChange={(e) => setPurpose(e.target.value)}
      />

      {/* Notes */}
      <Textarea
        label={t('loans.fields.notes')}
        rows={2}
        value={notes}
        onChange={(e) => setNotes(e.target.value)}
      />

      <div className="flex gap-3 pt-2">
        <Button type="button" variant="secondary" size="full" onClick={onClose}>
          {t('common.cancel')}
        </Button>
        <Button
          type="submit"
          size="full"
          isLoading={isSubmitting}
          disabled={!selectedCounterparty || selectedItems.length === 0 || !loanedAt}
        >
          {isSubmitting ? t('loans.create.submitting') : t('loans.create.submit')}
        </Button>
      </div>

      <CreateCounterpartyDialog
        open={createCounterpartyOpen}
        onOpenChange={setCreateCounterpartyOpen}
        initialName={counterpartySearch}
        onCreated={handleCounterpartyCreated}
      />
    </form>
  )
}

export default function CreateLoanDialog({ open, onOpenChange }: Props) {
  const { t } = useTranslation()

  return (
    <Dialog.Root open={open} onOpenChange={onOpenChange}>
      <Dialog.Portal>
        <Dialog.Overlay className="fixed inset-0 bg-black/40 z-40" />
        <Dialog.Content className="fixed left-1/2 top-1/2 -translate-x-1/2 -translate-y-1/2 z-50 w-full max-w-lg bg-white rounded-2xl shadow-xl p-6 focus:outline-none max-h-[90vh] overflow-y-auto">
          <div className="flex items-center justify-between mb-5">
            <Dialog.Title className="text-base font-semibold text-slate-900">
              {t('loans.create.title')}
            </Dialog.Title>
            <Dialog.Close className="text-slate-400 hover:text-slate-600 cursor-pointer">
              <X size={18} />
            </Dialog.Close>
          </div>

          {open && <CreateLoanForm onClose={() => onOpenChange(false)} />}
        </Dialog.Content>
      </Dialog.Portal>
    </Dialog.Root>
  )
}
