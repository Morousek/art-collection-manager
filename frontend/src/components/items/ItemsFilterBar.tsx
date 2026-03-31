import { Search } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { Input } from '../common/Input'

interface ItemsFilterBarProps {
  query: string
  onQueryChange: (query: string) => void
  // Future filters added here as optional prop pairs:
  // collectionId?: string
  // onCollectionChange?: (id: string | null) => void
}

export default function ItemsFilterBar({ query, onQueryChange }: ItemsFilterBarProps) {
  const { t } = useTranslation()

  return (
    <div className="flex items-center gap-3 mb-4">
      <Input
        size="sm"
        value={query}
        onChange={(e) => onQueryChange(e.target.value)}
        placeholder={t('items.searchPlaceholder')}
        leftIcon={<Search size={14} />}
        className="w-64"
      />
      {/* Filter slot — future filter dropdowns go here */}
      <div className="flex items-center gap-2 ml-auto" />
    </div>
  )
}
