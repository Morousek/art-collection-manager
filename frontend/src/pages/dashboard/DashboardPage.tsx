import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { useNavigate } from 'react-router'
import { useTranslation } from 'react-i18next'
import { authApi } from '../../api/auth.api'
import { QUERY_KEYS } from '../../constants/queryKeys'
import { Button } from '../../components/common/Button'
import { toast } from '../../hooks/useToast'

export default function DashboardPage() {
  const { t } = useTranslation()
  const navigate = useNavigate()
  const queryClient = useQueryClient()

  const { data: user } = useQuery({
    queryKey: QUERY_KEYS.me,
    queryFn: authApi.getMe,
  })

  const { mutate: logout, isPending } = useMutation({
    mutationFn: authApi.logout,
    onSuccess: () => {
      queryClient.removeQueries({ queryKey: QUERY_KEYS.me })
      toast({ variant: 'success', description: t('auth.logout.successToast') })
      navigate('/login')
    },
  })

  return (
    <div className="min-h-screen bg-slate-50 flex items-center justify-center">
      <div className="text-center">
        <h1 className="text-2xl font-bold text-slate-900 mb-2">
          Vítejte, {user?.firstName}
        </h1>
        <p className="text-slate-500 mb-6">{user?.organizationName}</p>
        <Button variant="secondary" isLoading={isPending} onClick={() => logout()}>
          Odhlásit se
        </Button>
      </div>
    </div>
  )
}
