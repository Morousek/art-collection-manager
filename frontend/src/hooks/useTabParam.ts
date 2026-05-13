import { useSearchParams } from 'react-router'

export function useTabParam<T extends string>(defaultTab: T) {
  const [searchParams, setSearchParams] = useSearchParams()
  const tab = (searchParams.get('tab') as T | null) ?? defaultTab

  function setTab(value: T) {
    setSearchParams({ tab: value }, { replace: true })
  }

  return [tab, setTab] as const
}
