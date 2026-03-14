import { api, unwrap } from './api'
import type { Account } from '@/types'

export const accountService = {
  getMyAccounts: () =>
    api.get<{ data: Account[] }>('/accounts/my').then(unwrap),

  getAccount: (id: string) =>
    api.get<{ data: Account }>(`/accounts/${id}`).then(unwrap),

  createAccount: (accountType: string) =>
    api.post<{ data: Account }>('/accounts', { accountType }).then(unwrap),
}
