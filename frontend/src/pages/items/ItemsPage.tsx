import { useState } from 'react'
import { useTranslation } from 'react-i18next'
import { Plus, Package } from 'lucide-react'
import { usePageHeader } from '../../hooks/usePageHeader'
import { Button } from '../../components/common/Button'
import { HeaderActions } from '../../components/common/HeaderActions'
import CreateItemDialog from '../../components/items/CreateItemDialog'

export default function ItemsPage() {
  const { t } = useTranslation()
  const [dialogOpen, setDialogOpen] = useState(false)

  usePageHeader({ breadcrumbs: [{ label: t('nav.items') }] })

  return (
    <div className="flex flex-col items-center justify-center py-24 text-center">
      <HeaderActions>
        <Button leftIcon={<Plus size={14} />} size="sm" onClick={() => setDialogOpen(true)}>
          {t('items.add')}
        </Button>
      </HeaderActions>
      <Package size={32} className="text-slate-300 mb-3" />
      <p className="text-sm font-medium text-slate-500 mb-1">{t('items.globalEmptyTitle')}</p>
      <p className="text-xs text-slate-400 max-w-xs">{t('items.globalEmptySubtitle')}</p>

      <CreateItemDialog open={dialogOpen} onOpenChange={setDialogOpen} />
    </div>
  )
}
