import { useState } from 'react'
import { useTranslation } from 'react-i18next'
import { Plus } from 'lucide-react'
import { usePageHeader } from '../../hooks/usePageHeader'
import { useAllItems } from '../../hooks/items/useItems'
import { useDebounce } from '../../hooks/useDebounce'
import { Button } from '../../components/common/Button'
import { HeaderActions } from '../../components/common/HeaderActions'
import ItemsTable from '../../components/items/ItemsTable'
import ItemsFilterBar from '../../components/items/ItemsFilterBar'
import Pagination from '../../components/common/Pagination'
import CreateItemDialog from '../../components/items/CreateItemDialog'

export default function ItemsPage() {
  const { t } = useTranslation()
  const [dialogOpen, setDialogOpen] = useState(false)
  const [page, setPage] = useState(0)
  const [query, setQuery] = useState('')
  const debouncedQuery = useDebounce(query, 300)

  usePageHeader({ breadcrumbs: [{ label: t('nav.items') }] })

  const { data, isLoading } = useAllItems({ query: debouncedQuery || undefined, page, size: 20 })

  function handleQueryChange(value: string) {
    setQuery(value)
    setPage(0)
  }

  return (
    <div>
      <HeaderActions>
        <Button leftIcon={<Plus size={14} />} size="sm" onClick={() => setDialogOpen(true)}>
          {t('items.add')}
        </Button>
      </HeaderActions>

      <ItemsFilterBar query={query} onQueryChange={handleQueryChange} />

      <ItemsTable
        items={data?.content ?? []}
        showCollection
        isLoading={isLoading}
      />

      {data && (
        <Pagination
          page={data.page}
          totalPages={data.totalPages}
          totalElements={data.totalElements}
          onPageChange={setPage}
        />
      )}

      <CreateItemDialog open={dialogOpen} onOpenChange={setDialogOpen} />
    </div>
  )
}
