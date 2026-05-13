import { useQuery } from '@tanstack/react-query'
import { authApi } from '../api/auth.api'
import { QUERY_KEYS } from '../constants/queryKeys'

export function useMe() {
  return useQuery({
    queryKey: QUERY_KEYS.me,
    queryFn: authApi.getMe,
  })
}
