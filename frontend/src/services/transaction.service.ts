import { api, unwrap } from './api'
import type { Transaction, FundTransferRequest, PagedResponse } from '@/types'

export const transactionService = {
  getHistory: (accountNumber: string, page = 0, size = 20) =>
    api.get<{ data: PagedResponse<Transaction> }>(
      `/transactions/history/${accountNumber}?page=${page}&size=${size}`
    ).then(unwrap),

  fundTransfer: (body: FundTransferRequest) =>
    api.post<{ data: Transaction }>('/transactions/fund-transfer', body).then(unwrap),

  neftTransfer: (body: FundTransferRequest) =>
    api.post<{ data: Transaction }>('/transactions/neft', body).then(unwrap),

  getByReference: (ref: string) =>
    api.get<{ data: Transaction }>(`/transactions/${ref}`).then(unwrap),
}
