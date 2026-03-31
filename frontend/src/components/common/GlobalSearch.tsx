import { useState, useRef, useEffect } from 'react'
import { useNavigate } from 'react-router'
import { useTranslation } from 'react-i18next'
import { Search, Image } from 'lucide-react'
import { Input } from './Input/Input'
import { useDebounce } from '../../hooks/useDebounce'
import { useItemSuggest } from '../../hooks/items/useItems'

export default function GlobalSearch() {
  const { t } = useTranslation()
  const navigate = useNavigate()
  const [query, setQuery] = useState('')
  const [open, setOpen] = useState(false)
  const debouncedQuery = useDebounce(query.trim(), 300)
  const containerRef = useRef<HTMLDivElement>(null)
  const inputRef = useRef<HTMLInputElement>(null)

  const { data: suggestions = [], isFetching } = useItemSuggest(debouncedQuery)

  const showDropdown = open && debouncedQuery.length >= 2

  useEffect(() => {
    function handleClickOutside(e: MouseEvent) {
      if (containerRef.current && !containerRef.current.contains(e.target as Node)) {
        setOpen(false)
      }
    }
    document.addEventListener('mousedown', handleClickOutside)
    return () => document.removeEventListener('mousedown', handleClickOutside)
  }, [])

  function handleSelect(itemId: string) {
    setOpen(false)
    setQuery('')
    navigate(`/items/${itemId}`)
  }

  function handleKeyDown(e: React.KeyboardEvent) {
    if (e.key === 'Escape') {
      setOpen(false)
      inputRef.current?.blur()
    }
  }

  return (
    <div ref={containerRef} className="relative">
      <Input
        ref={inputRef}
        size="sm"
        value={query}
        onChange={(e) => { setQuery(e.target.value); setOpen(true) }}
        onFocus={() => setOpen(true)}
        onKeyDown={handleKeyDown}
        placeholder={t('nav.searchPlaceholder')}
        leftIcon={<Search size={14} />}
        className="w-[200px] !h-8 !text-xs"
      />

      {showDropdown && (
        <div className="absolute top-full right-0 mt-1 w-[340px] bg-white border border-slate-200 rounded-lg shadow-lg z-50 overflow-hidden">
          {isFetching ? (
            <div className="px-3 py-4 text-xs text-slate-400 text-center">{t('nav.searchPlaceholder')}</div>
          ) : suggestions.length === 0 ? (
            <div className="px-3 py-4 text-xs text-slate-400 text-center">{t('groups.addItem.noResults')}</div>
          ) : (
            <ul>
              {suggestions.map((item) => (
                <li key={item.id}>
                  <button
                    onClick={() => handleSelect(item.id)}
                    className="flex items-center gap-3 w-full px-3 py-2.5 text-left hover:bg-slate-50 transition-colors"
                  >
                    <div className="size-8 rounded bg-slate-100 flex items-center justify-center shrink-0 overflow-hidden">
                      {item.thumbnailUrl ? (
                        <img src={item.thumbnailUrl} alt="" className="size-full object-cover" />
                      ) : (
                        <Image size={14} className="text-slate-300" />
                      )}
                    </div>
                    <div className="flex flex-col min-w-0">
                      <span className="text-xs font-medium text-slate-900 truncate">{item.name}</span>
                      <span className="text-[10px] text-slate-500 truncate">
                        {item.collectionName}
                        {item.inventoryNumber && ` · ${item.inventoryNumber}`}
                      </span>
                    </div>
                  </button>
                </li>
              ))}
            </ul>
          )}
        </div>
      )}
    </div>
  )
}
