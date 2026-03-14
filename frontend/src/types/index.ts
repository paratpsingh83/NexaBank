// ── Auth ──────────────────────────────────────────────────────────────────────
export interface User {
  id: string
  email: string
  firstName: string
  lastName: string
  phoneNumber: string
  role: 'CUSTOMER' | 'ADMIN'
  status: 'ACTIVE' | 'SUSPENDED' | 'LOCKED'
  kycStatus: 'PENDING' | 'VERIFIED' | 'REJECTED'
  createdAt: string
}

export interface AuthResponse {
  accessToken: string
  refreshToken: string
  tokenType: string
  expiresIn: number
  user: User
}

export interface LoginRequest {
  email: string
  password: string
}

export interface RegisterRequest {
  firstName: string
  lastName: string
  email: string
  password: string
  phoneNumber: string
  dateOfBirth: string
  panNumber: string
  aadharNumber: string
}

// ── Accounts ──────────────────────────────────────────────────────────────────
export interface Account {
  id: string
  accountNumber: string
  accountType: 'SAVINGS' | 'CURRENT' | 'FIXED_DEPOSIT'
  status: 'ACTIVE' | 'FROZEN' | 'CLOSED'
  balance: number
  availableBalance: number
  currency: string
  userId: string
  createdAt: string
}

// ── Transactions ──────────────────────────────────────────────────────────────
export type TransactionType =
  | 'FUND_TRANSFER' | 'NEFT' | 'RTGS' | 'IMPS' | 'UPI'
  | 'CASH_DEPOSIT' | 'CASH_WITHDRAWAL' | 'EMI_DEBIT'
  | 'INTEREST_CREDIT' | 'REFUND' | 'REVERSAL'

export type TransactionStatus = 'PENDING' | 'PROCESSING' | 'COMPLETED' | 'FAILED' | 'REVERSED'

export interface Transaction {
  id: string
  referenceNumber: string
  fromAccountNumber: string
  toAccountNumber: string
  transactionType: TransactionType
  status: TransactionStatus
  amount: number
  fees: number
  netAmount: number
  description: string
  createdAt: string
  completedAt: string | null
}

export interface FundTransferRequest {
  fromAccountNumber: string
  toAccountNumber: string
  amount: number
  description: string
  transactionType: 'FUND_TRANSFER' | 'NEFT' | 'IMPS'
  idempotencyKey?: string
}

// ── Payments ──────────────────────────────────────────────────────────────────
export type PaymentType = 'UPI' | 'CARD_DEBIT' | 'CARD_CREDIT' | 'NET_BANKING' | 'WALLET' | 'BILL_PAYMENT'
export type PaymentStatus = 'INITIATED' | 'PROCESSING' | 'COMPLETED' | 'FAILED' | 'REFUNDED' | 'CANCELLED'

export interface Payment {
  id: string
  paymentReference: string
  userId: string
  paymentType: PaymentType
  status: PaymentStatus
  amount: number
  merchantName: string
  description: string
  fees: number
  createdAt: string
  completedAt: string | null
}

// ── Loans ─────────────────────────────────────────────────────────────────────
export type LoanType = 'PERSONAL' | 'HOME' | 'VEHICLE' | 'EDUCATION' | 'GOLD' | 'BUSINESS'
export type LoanStatus = 'APPLIED' | 'UNDER_REVIEW' | 'APPROVED' | 'DISBURSED' | 'ACTIVE' | 'CLOSED' | 'REJECTED'

export interface Loan {
  id: string
  loanNumber: string
  loanType: LoanType
  status: LoanStatus
  principalAmount: number
  outstandingBalance: number
  interestRate: number
  tenureMonths: number
  emiAmount: number
  emiDay: number
  emisPaid: number
  purpose: string
  disbursedAt: string | null
  createdAt: string
}

export interface EmiScheduleItem {
  installmentNumber: number
  dueDate: string
  emiAmount: number
  principalComponent: number
  interestComponent: number
  outstandingAfter: number
  status: 'PENDING' | 'PAID' | 'OVERDUE' | 'WAIVED'
  paidOn: string | null
}

export interface EmiCalculation {
  principalAmount: number
  interestRate: number
  tenureMonths: number
  monthlyEmi: number
  totalPayable: number
  totalInterest: number
}

// ── Statements ────────────────────────────────────────────────────────────────
export interface Statement {
  id: string
  accountId: string
  accountNumber: string
  statementMonth: string
  status: 'GENERATING' | 'COMPLETED' | 'FAILED'
  downloadUrl: string | null
  urlExpiresAt: string | null
  createdAt: string
}

// ── API Wrapper ───────────────────────────────────────────────────────────────
export interface ApiResponse<T> {
  success: boolean
  message: string
  data: T
  timestamp: string
}

export interface PagedResponse<T> {
  content: T[]
  totalElements: number
  totalPages: number
  size: number
  number: number
}
