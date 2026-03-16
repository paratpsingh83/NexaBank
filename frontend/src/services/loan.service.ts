import { api, unwrap } from './api'
import type { Loan, EmiScheduleItem, EmiCalculation } from '@/types'

export const loanService = {
  getMyLoans: () =>
    api.get<{ data: Loan[] }>('/loans').then(unwrap),

  applyForLoan: (body: {
    loanType: string; principalAmount: number; interestRate: number
    tenureMonths: number; accountNumber: string; emiDay?: number; purpose: string
  }) =>
    api.post<{ data: Loan }>('/loans/apply', body).then(unwrap),

  getEmiSchedule: (loanId: string) =>
    api.get<{ data: { schedule: EmiScheduleItem[]; emiAmount: number; outstandingBalance: number } }>(
      `/loans/${loanId}/schedule`
    ).then(unwrap),

  calculateEmi: (principal: number, interestRate: number, tenureMonths: number) =>
    api.get<{ data: EmiCalculation }>(
      `/loans/calculate-emi?principal=${principal}&interestRate=${interestRate}&tenureMonths=${tenureMonths}`
    ).then(unwrap),

  payEmi: (loanId: string, transactionRef: string) =>
    api.post<{ data: unknown }>(
      `/loans/${loanId}/pay-emi?transactionRef=${transactionRef}`
    ).then(unwrap),
}