import { useState, useCallback } from 'react'
import { PiggyBank, Calculator, ChevronDown, ChevronUp, Plus } from 'lucide-react'
import { useApi, useAsyncAction } from '@/hooks/useApi'
import { loanService } from '@/services/loan.service'
import { accountService } from '@/services/account.service'
import { Alert, Modal, Spinner, StatusBadge, EmptyState, Skeleton } from '@/components/ui'
import { formatCurrency, formatDate, formatCompactCurrency } from '@/utils/format'
import type { Loan, EmiScheduleItem, EmiCalculation } from '@/types'

const LOAN_TYPES = [
  { value: 'PERSONAL',  label: 'Personal Loan',  rate: '10.5' },
  { value: 'HOME',      label: 'Home Loan',       rate: '8.5'  },
  { value: 'VEHICLE',   label: 'Vehicle Loan',    rate: '9.0'  },
  { value: 'EDUCATION', label: 'Education Loan',  rate: '8.0'  },
  { value: 'GOLD',      label: 'Gold Loan',       rate: '7.5'  },
  { value: 'BUSINESS',  label: 'Business Loan',   rate: '12.0' },
]

// ── EMI Calculator widget ────────────────────────────────────────────────────
function EmiCalculator() {
  const [principal, setPrincipal] = useState('500000')
  const [rate, setRate]           = useState('10.5')
  const [tenure, setTenure]       = useState('36')
  const [result, setResult]       = useState<EmiCalculation | null>(null)
  const { loading, error, run } = useAsyncAction()

  const calculate = useCallback(async () => {
    const res = await run(() => loanService.calculateEmi(+principal, +rate, +tenure))
    if (res) setResult(res)
  }, [principal, rate, tenure, run])

  return (
    <div className="card p-6">
      <div className="flex items-center gap-2 mb-5">
        <Calculator size={18} className="text-navy-600" />
        <h3 className="font-semibold text-slate-800">EMI Calculator</h3>
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-3 gap-4 mb-4">
        <div>
          <label className="label">Loan Amount (₹)</label>
          <input type="number" className="input" value={principal} onChange={e => setPrincipal(e.target.value)} placeholder="500000" />
        </div>
        <div>
          <label className="label">Interest Rate (% p.a.)</label>
          <input type="number" className="input" step="0.1" value={rate} onChange={e => setRate(e.target.value)} placeholder="10.5" />
        </div>
        <div>
          <label className="label">Tenure (months)</label>
          <input type="number" className="input" value={tenure} onChange={e => setTenure(e.target.value)} placeholder="36" />
        </div>
      </div>

      <button onClick={calculate} disabled={loading} className="btn-primary">
        {loading ? <Spinner size={16} /> : 'Calculate EMI'}
      </button>

      {error && <Alert variant="error" className="mt-3">{error}</Alert>}

      {result && (
        <div className="mt-5 grid grid-cols-3 gap-3 animate-fade-in">
          {[
            { label: 'Monthly EMI',      value: formatCurrency(result.monthlyEmi) },
            { label: 'Total Payable',    value: formatCompactCurrency(result.totalPayable) },
            { label: 'Total Interest',   value: formatCompactCurrency(result.totalInterest) },
          ].map(({ label, value }) => (
            <div key={label} className="bg-navy-50 rounded-xl p-3 text-center">
              <p className="text-xs text-navy-500 mb-1">{label}</p>
              <p className="font-display font-semibold text-navy-800 text-base">{value}</p>
            </div>
          ))}
        </div>
      )}
    </div>
  )
}

// ── EMI Schedule accordion ────────────────────────────────────────────────────
function LoanCard({ loan }: { loan: Loan }) {
  const [open, setOpen] = useState(false)
  const { data: schedule, loading } = useApi(
    () => open ? loanService.getEmiSchedule(loan.id) : Promise.resolve(null),
    [open, loan.id]
  )

  const progressPct = loan.tenureMonths > 0 ? (loan.emisPaid / loan.tenureMonths) * 100 : 0

  return (
    <div className="card overflow-hidden">
      <div className="p-5">
        <div className="flex items-start justify-between gap-4">
          <div className="flex items-center gap-3">
            <div className="w-10 h-10 rounded-xl bg-navy-50 flex items-center justify-center">
              <PiggyBank size={18} className="text-navy-600" />
            </div>
            <div>
              <p className="text-sm font-semibold text-slate-800">{loan.loanType.replace('_', ' ')} Loan</p>
              <p className="text-xs text-slate-400 font-mono">{loan.loanNumber}</p>
            </div>
          </div>
          <StatusBadge status={loan.status} />
        </div>

        <div className="grid grid-cols-2 sm:grid-cols-4 gap-3 mt-4">
          {[
            { label: 'Principal',    value: formatCompactCurrency(loan.principalAmount) },
            { label: 'Outstanding',  value: formatCompactCurrency(loan.outstandingBalance) },
            { label: 'Monthly EMI',  value: formatCurrency(loan.emiAmount) },
            { label: 'Interest',     value: `${loan.interestRate}% p.a.` },
          ].map(({ label, value }) => (
            <div key={label} className="bg-slate-50 rounded-xl p-3">
              <p className="text-xs text-slate-400 mb-0.5">{label}</p>
              <p className="text-sm font-semibold text-slate-800">{value}</p>
            </div>
          ))}
        </div>

        {/* Progress bar */}
        <div className="mt-4">
          <div className="flex justify-between text-xs text-slate-500 mb-1">
            <span>{loan.emisPaid} EMIs paid</span>
            <span>{loan.tenureMonths - loan.emisPaid} remaining</span>
          </div>
          <div className="h-2 bg-slate-100 rounded-full overflow-hidden">
            <div className="h-full bg-navy-600 rounded-full transition-all" style={{ width: `${progressPct}%` }} />
          </div>
        </div>

        <button onClick={() => setOpen(o => !o)} className="mt-4 text-xs font-medium text-navy-600 flex items-center gap-1 hover:underline">
          {open ? <><ChevronUp size={13} /> Hide schedule</> : <><ChevronDown size={13} /> View EMI schedule</>}
        </button>
      </div>

      {open && (
        <div className="border-t border-slate-100 overflow-x-auto animate-fade-in">
          {loading ? (
            <div className="p-4 space-y-2">
              {Array.from({ length: 4 }).map((_, i) => <Skeleton key={i} className="h-8 rounded-lg" />)}
            </div>
          ) : (
            <table className="w-full text-xs">
              <thead>
                <tr className="bg-slate-50">
                  {['#', 'Due Date', 'EMI', 'Principal', 'Interest', 'Balance', 'Status'].map(h => (
                    <th key={h} className="px-3 py-2 text-left font-semibold text-slate-500 uppercase tracking-wide">{h}</th>
                  ))}
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-50">
                {(schedule?.schedule ?? []).map((e: EmiScheduleItem) => (
                  <tr key={e.installmentNumber} className={e.status === 'PAID' ? 'bg-emerald-50/40' : e.status === 'OVERDUE' ? 'bg-red-50/40' : ''}>
                    <td className="px-3 py-2 font-mono">{e.installmentNumber}</td>
                    <td className="px-3 py-2">{formatDate(e.dueDate)}</td>
                    <td className="px-3 py-2 font-mono font-medium">{formatCurrency(e.emiAmount)}</td>
                    <td className="px-3 py-2 font-mono text-navy-600">{formatCurrency(e.principalComponent)}</td>
                    <td className="px-3 py-2 font-mono text-amber-600">{formatCurrency(e.interestComponent)}</td>
                    <td className="px-3 py-2 font-mono">{formatCurrency(e.outstandingAfter)}</td>
                    <td className="px-3 py-2"><StatusBadge status={e.status} /></td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
        </div>
      )}
    </div>
  )
}

// ── Apply modal ───────────────────────────────────────────────────────────────
function ApplyModal({ open, onClose, onSuccess }: { open: boolean; onClose: () => void; onSuccess: () => void }) {
  const { data: accounts } = useApi(() => accountService.getMyAccounts())
  const { loading, error, run, clearError } = useAsyncAction()
  const [form, setForm] = useState({
    loanType: 'PERSONAL', principalAmount: '', tenureMonths: '36', accountNumber: '', purpose: '',
    interestRate: LOAN_TYPES[0].rate,
  })

  const selectedType = LOAN_TYPES.find(l => l.value === form.loanType)

  const set = (k: string) => (e: React.ChangeEvent<HTMLInputElement | HTMLSelectElement | HTMLTextAreaElement>) =>
    setForm(f => ({ ...f, [k]: e.target.value }))

  const handleApply = async () => {
    const res = await run(() => loanService.applyForLoan({
      ...form,
      principalAmount: +form.principalAmount,
      tenureMonths: +form.tenureMonths,
      interestRate: +form.interestRate,
    }))
    if (res) { onClose(); onSuccess() }
  }

  return (
    <Modal open={open} onClose={() => { onClose(); clearError() }} title="Apply for a Loan">
      <div className="space-y-4">
        <div>
          <label className="label">Loan Type</label>
          <select className="input" value={form.loanType} onChange={e => {
            const t = LOAN_TYPES.find(l => l.value === e.target.value)!
            setForm(f => ({ ...f, loanType: e.target.value, interestRate: t.rate }))
          }}>
            {LOAN_TYPES.map(l => <option key={l.value} value={l.value}>{l.label} — {l.rate}% p.a.</option>)}
          </select>
        </div>

        <div className="grid grid-cols-2 gap-3">
          <div>
            <label className="label">Loan Amount (₹)</label>
            <input type="number" className="input" placeholder="500000" value={form.principalAmount} onChange={set('principalAmount')} />
          </div>
          <div>
            <label className="label">Tenure (months)</label>
            <input type="number" className="input" placeholder="36" min="3" max="360" value={form.tenureMonths} onChange={set('tenureMonths')} />
          </div>
        </div>

        <div>
          <label className="label">Disbursement Account</label>
          <select className="input" value={form.accountNumber} onChange={set('accountNumber')}>
            <option value="">Select account</option>
            {accounts?.map(a => <option key={a.id} value={a.accountNumber}>{a.accountType} ••••{a.accountNumber.slice(-4)}</option>)}
          </select>
        </div>

        <div>
          <label className="label">Purpose</label>
          <input className="input" placeholder="e.g. Home renovation" value={form.purpose} onChange={set('purpose')} />
        </div>

        {form.principalAmount && form.tenureMonths && (
          <div className="bg-navy-50 rounded-xl p-3 text-xs text-navy-700">
            <p className="font-medium mb-1">Estimated EMI at {selectedType?.rate}% p.a.</p>
            <p className="font-mono text-base font-semibold">
              {formatCurrency(
                (() => {
                  const P = +form.principalAmount, r = +selectedType!.rate / 100 / 12, n = +form.tenureMonths
                  if (!r) return P / n
                  return P * r * Math.pow(1 + r, n) / (Math.pow(1 + r, n) - 1)
                })()
              )}/month
            </p>
          </div>
        )}

        {error && <Alert variant="error">{error}</Alert>}

        <div className="flex gap-3 pt-2">
          <button onClick={onClose} className="btn-secondary flex-1">Cancel</button>
          <button onClick={handleApply} disabled={loading || !form.principalAmount || !form.accountNumber} className="btn-primary flex-1">
            {loading ? <Spinner size={16} /> : 'Submit Application'}
          </button>
        </div>
      </div>
    </Modal>
  )
}

// ── Main page ─────────────────────────────────────────────────────────────────
export default function LoansPage() {
  const { data: loans, loading, error, refetch } = useApi(() => loanService.getMyLoans())
  const [showApply, setShowApply] = useState(false)

  return (
    <div className="space-y-6 animate-fade-in">
      <div className="flex items-center justify-between">
        <div>
          <h2 className="font-display text-xl font-semibold text-slate-900">Loans</h2>
          <p className="text-sm text-slate-500 mt-0.5">{loans?.length ?? 0} loan(s)</p>
        </div>
        <button onClick={() => setShowApply(true)} className="btn-primary">
          <Plus size={16} /> Apply for Loan
        </button>
      </div>

      <EmiCalculator />

      {loading ? (
        <div className="space-y-4">
          {Array.from({ length: 2 }).map((_, i) => <Skeleton key={i} className="h-48 rounded-2xl" />)}
        </div>
      ) : error ? (
        <Alert variant="error">{error}</Alert>
      ) : loans?.length === 0 ? (
        <EmptyState icon={<PiggyBank size={40} />} title="No loans yet" description="Apply for a loan and track your EMIs here" />
      ) : (
        <div className="space-y-4">
          {loans?.map(l => <LoanCard key={l.id} loan={l} />)}
        </div>
      )}

      <ApplyModal open={showApply} onClose={() => setShowApply(false)} onSuccess={refetch} />
    </div>
  )
}
