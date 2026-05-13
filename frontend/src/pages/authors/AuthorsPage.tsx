import { useState } from 'react'
import { useTranslation } from 'react-i18next'
import { Plus, Search } from 'lucide-react'
import { usePageHeader } from '../../hooks/usePageHeader'
import { useCreators } from '../../hooks/creators/useCreators'
import { useDebounce } from '../../hooks/useDebounce'
import { Button } from '../../components/common/Button'
import { HeaderActions } from '../../components/common/HeaderActions'
import { Input } from '../../components/common/Input'
import Pagination from '../../components/common/Pagination'
import CreatorsTable from '../../components/creators/CreatorsTable'
import CreateCreatorDialog from '../../components/creators/CreateCreatorDialog'

export default function AuthorsPage() {
  const { t } = useTranslation()
  const [dialogOpen, setDialogOpen] = useState(false)
  const [page, setPage] = useState(0)
  const [query, setQuery] = useState('')
  const debouncedQuery = useDebounce(query, 300)

  usePageHeader({ breadcrumbs: [{ label: t('nav.authors') }] })

  const { data, isLoading } = useCreators({ query: debouncedQuery || undefined, page, size: 20 })

  function handleQueryChange(value: string) {
    setQuery(value)
    setPage(0)
  }

  return (
    <div>
      <HeaderActions>
        <Button leftIcon={<Plus size={14} />} size="sm" onClick={() => setDialogOpen(true)}>
          {t('creators.new')}
        </Button>
      </HeaderActions>

      <div className="flex items-center gap-3 mb-4">
        <Input
          placeholder={t('creators.searchPlaceholder')}
          leftIcon={<Search size={14} />}
          value={query}
          onChange={(e) => handleQueryChange(e.target.value)}
          size="sm"
          className="w-64"
        />
        <div className="flex items-center gap-2 ml-auto" />
      </div>

      <CreatorsTable creators={data?.content ?? []} isLoading={isLoading} />

      {data && (
        <Pagination
          page={data.page}
          totalPages={data.totalPages}
          totalElements={data.totalElements}
          onPageChange={setPage}
        />
      )}

      <CreateCreatorDialog open={dialogOpen} onOpenChange={setDialogOpen} />
    </div>
  )
}
