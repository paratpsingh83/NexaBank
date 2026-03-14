import { format, formatDistanceToNow } from 'date-fns'

export const formatCurrency = (amount: number, currency = 'INR') =>
  new Intl.NumberFormat('en-IN', { style: 'currency', currency, minimumFractionDigits: 2 }).format(amount)

export const formatCompactCurrency = (amount: number) => {
  if (amount >= 10_000_000) return `₹${(amount / 10_000_000).toFixed(2)}Cr`
  if (amount >= 100_000)    return `₹${(amount / 100_000).toFixed(2)}L`
  if (amount >= 1_000)      return `₹${(amount / 1_000).toFixed(1)}K`
  return `₹${amount.toFixed(2)}`
}

export const formatDate = (iso: string) => format(new Date(iso), 'dd MMM yyyy')
export const formatDateTime = (iso: string) => format(new Date(iso), 'dd MMM yyyy, h:mm a')
export const formatRelative = (iso: string) => formatDistanceToNow(new Date(iso), { addSuffix: true })
export const formatMonthYear = (iso: string) => format(new Date(iso), 'MMMM yyyy')

export const maskAccountNumber = (n: string) =>
  n.length > 8 ? `${'•'.repeat(n.length - 4)}${n.slice(-4)}` : n

export const generateIdempotencyKey = () =>
  `${Date.now()}-${Math.random().toString(36).slice(2, 9)}`
