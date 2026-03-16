import { api, unwrap } from './api'
import type { Payment, Statement } from '@/types'

export const paymentService = {
  getMyPayments: (page = 0, size = 20) =>
    api.get<{ data: { content: Payment[]; totalElements: number } }>(
      `/payments/history?page=${page}&size=${size}`
    ).then(unwrap),

  initiateUpi: (body: {
    fromAccountNumber: string
    upiId: string
    amount: number
    description: string
  }) => api.post<{ data: Payment }>('/payments/upi', body).then(unwrap),
}

export const statementService = {
  getMyStatements: () =>
    api.get<{ data: Statement[] }>('/statements').then(unwrap),

  generateStatement: (accountId: string, accountNumber: string, year: number, month: number) =>
    api.get<{ data: Statement }>(
      `/statements/generate?accountId=${accountId}&accountNumber=${accountNumber}&year=${year}&month=${month}`
    ).then(unwrap),
}