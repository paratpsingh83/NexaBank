import { clsx } from 'clsx'
import { Loader2 } from 'lucide-react'
import type { ReactNode, InputHTMLAttributes, SelectHTMLAttributes } from 'react'

// ── Spinner ───────────────────────────────────────────────────────────────────
export const Spinner = ({ size = 16, className = '' }: { size?: number; className?: string }) => (
  <Loader2 size={size} className={clsx('animate-spin', className)} />
)

// ── Skeleton ──────────────────────────────────────────────────────────────────
export const Skeleton = ({ className = '' }: { className?: string }) => (
  <div className={clsx('skeleton', className)} />
)

// ── Input ─────────────────────────────────────────────────────────────────────
interface InputProps extends InputHTMLAttributes<HTMLInputElement> {
  label?: string
  error?: string
  hint?: string
  leftIcon?: ReactNode
}
export const Input = ({ label, error, hint, leftIcon, className = '', ...props }: InputProps) => (
  <div className="space-y-1">
    {label && <label className="label">{label}</label>}
    <div className="relative">
      {leftIcon && (
        <span className="absolute left-3 top-1/2 -translate-y-1/2 text-slate-400">{leftIcon}</span>
      )}
      <input className={clsx('input', leftIcon && 'pl-10', error && 'border-red-400 focus:ring-red-300', className)} {...props} />
    </div>
    {error && <p className="text-xs text-red-500">{error}</p>}
    {hint && !error && <p className="text-xs text-slate-400">{hint}</p>}
  </div>
)

// ── Select ────────────────────────────────────────────────────────────────────
interface SelectProps extends SelectHTMLAttributes<HTMLSelectElement> {
  label?: string
  error?: string
  options: { value: string; label: string }[]
}
export const Select = ({ label, error, options, className = '', ...props }: SelectProps) => (
  <div className="space-y-1">
    {label && <label className="label">{label}</label>}
    <select className={clsx('input', error && 'border-red-400', className)} {...props}>
      {options.map(o => <option key={o.value} value={o.value}>{o.label}</option>)}
    </select>
    {error && <p className="text-xs text-red-500">{error}</p>}
  </div>
)

// ── Alert ─────────────────────────────────────────────────────────────────────
type AlertVariant = 'error' | 'success' | 'warning' | 'info'
const alertStyles: Record<AlertVariant, string> = {
  error:   'bg-red-50 border-red-200 text-red-800',
  success: 'bg-emerald-50 border-emerald-200 text-emerald-800',
  warning: 'bg-amber-50 border-amber-200 text-amber-800',
  info:    'bg-blue-50 border-blue-200 text-blue-800',
}
export const Alert = ({ variant = 'info', children }: { variant?: AlertVariant; children: ReactNode }) => (
  <div className={clsx('px-4 py-3 rounded-xl border text-sm font-medium', alertStyles[variant])}>
    {children}
  </div>
)

// ── Empty State ───────────────────────────────────────────────────────────────
export const EmptyState = ({ icon, title, description }: { icon: ReactNode; title: string; description?: string }) => (
  <div className="flex flex-col items-center justify-center py-16 text-center">
    <div className="text-slate-300 mb-4">{icon}</div>
    <h3 className="text-sm font-semibold text-slate-700 mb-1">{title}</h3>
    {description && <p className="text-xs text-slate-400 max-w-xs">{description}</p>}
  </div>
)

// ── Stats Card ────────────────────────────────────────────────────────────────
export const StatCard = ({
  label, value, sub, icon, accent = false,
}: { label: string; value: string; sub?: string; icon?: ReactNode; accent?: boolean }) => (
  <div className={clsx('card p-5 flex items-start justify-between', accent && 'bg-navy-600 border-navy-700')}>
    <div>
      <p className={clsx('text-xs font-medium mb-1', accent ? 'text-navy-200' : 'text-slate-500')}>{label}</p>
      <p className={clsx('text-2xl font-display font-semibold tracking-tight', accent ? 'text-white' : 'text-slate-900')}>{value}</p>
      {sub && <p className={clsx('text-xs mt-1', accent ? 'text-navy-300' : 'text-slate-400')}>{sub}</p>}
    </div>
    {icon && (
      <div className={clsx('p-2.5 rounded-xl', accent ? 'bg-white/10' : 'bg-slate-50 text-slate-400')}>
        {icon}
      </div>
    )}
  </div>
)

// ── Modal ─────────────────────────────────────────────────────────────────────
export const Modal = ({ open, onClose, title, children }: {
  open: boolean; onClose: () => void; title: string; children: ReactNode
}) => {
  if (!open) return null
  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4">
      <div className="absolute inset-0 bg-black/40 backdrop-blur-sm" onClick={onClose} />
      <div className="relative bg-white rounded-2xl shadow-card-lg w-full max-w-lg max-h-[90vh] overflow-y-auto animate-slide-up">
        <div className="flex items-center justify-between px-6 py-4 border-b border-slate-100">
          <h2 className="text-base font-semibold text-slate-900">{title}</h2>
          <button onClick={onClose} className="btn-ghost p-1 -mr-1">✕</button>
        </div>
        <div className="p-6">{children}</div>
      </div>
    </div>
  )
}

// ── Badge helpers ─────────────────────────────────────────────────────────────
export const StatusBadge = ({ status }: { status: string }) => {
  const map: Record<string, string> = {
    COMPLETED: 'badge-green', ACTIVE: 'badge-green', DISBURSED: 'badge-green', VERIFIED: 'badge-green', PAID: 'badge-green',
    PENDING: 'badge-yellow', PROCESSING: 'badge-yellow', APPLIED: 'badge-yellow', UNDER_REVIEW: 'badge-yellow',
    FAILED: 'badge-red', REJECTED: 'badge-red', FROZEN: 'badge-red', DEFAULTED: 'badge-red', OVERDUE: 'badge-red',
    REVERSED: 'badge-gray', CANCELLED: 'badge-gray', CLOSED: 'badge-gray',
  }
  return <span className={map[status] ?? 'badge-gray'}>{status.replace(/_/g, ' ')}</span>
}
