import { useState } from 'react'
import { Wallet, QrCode, CreditCard, Building, Plus } from 'lucide-react'
import { useApi, useAsyncAction } from '@/hooks/useApi'
import { paymentService } from '@/services/payment.service'
import { accountService } from '@/services/account.service'
import { Alert, Modal, Spinner, StatusBadge, EmptyState, Skeleton } from '@/components/ui'
import { formatCurrency, formatDateTime } from '@/utils/format'
import type { Payment } from '@/types'

const PAYMENT_ICONS: Record<string, React.ReactNode> = {
  UPI:         <QrCode size={15} />,
  CARD_DEBIT:  <CreditCard size={15} />,
  CARD_CREDIT: <CreditCard size={15} />,
  NET_BANKING: <Building size={15} />,
  WALLET:      <Wallet size={15} />,
  BILL_PAYMENT:<Building size={15} />,
}

function PaymentRow({ p }: { p: Payment }) {
  return (
    <div className="flex items-center gap-4 py-3.5 hover:bg-slate-50 px-3 -mx-3 rounded-xl transition-colors">
      <div className="w-9 h-9 rounded-xl bg-slate-100 text-slate-500 flex items-center justify-center flex-shrink-0">
        {PAYMENT_ICONS[p.paymentType] ?? <Wallet size={15} />}
      </div>
      <div className="flex-1 min-w-0">
        <p className="text-sm font-medium text-slate-800 truncate">{p.merchantName || p.description || p.paymentType}</p>
        <p className="text-xs text-slate-400">{formatDateTime(p.createdAt)} · <span className="font-mono">{p.paymentReference}</span></p>
      </div>
      <div className="text-right flex-shrink-0 space-y-1">
        <p className="text-sm font-mono font-medium text-red-600">−{formatCurrency(p.amount)}</p>
        <StatusBadge status={p.status} />
      </div>
    </div>
  )
}

export default function PaymentsPage() {
  const { data: accounts } = useApi(() => accountService.getMyAccounts())
  const { data, loading, error, refetch } = useApi(() => paymentService.getMyPayments())
  const { loading: paying, error: payErr, run, clearError } = useAsyncAction()

  const [showModal, setShowModal] = useState(false)
  const [form, setForm] = useState({ fromAccountNumber: '', upiId: '', amount: '', description: '' })

  const payments = data?.content ?? []

  const handlePay = async () => {
    const res = await run(() => paymentService.initiateUpi({
      ...form,
      amount: parseFloat(form.amount),
    }))
    if (res) { setShowModal(false); refetch() }
  }

  return (
    <div className="space-y-6 animate-fade-in">
      <div className="flex items-center justify-between">
        <div>
          <h2 className="font-display text-xl font-semibold text-slate-900">Payments</h2>
          <p className="text-sm text-slate-500 mt-0.5">{data?.totalElements ?? 0} total payments</p>
        </div>
        <button onClick={() => setShowModal(true)} className="btn-primary">
          <Plus size={16} /> New Payment
        </button>
      </div>

      {/* Payment method quick-select tiles */}
      <div className="grid grid-cols-2 sm:grid-cols-4 gap-4">
        {[
          { type: 'UPI',         label: 'UPI / QR',      icon: <QrCode size={22} />,    color: 'bg-violet-50 text-violet-600 border-violet-100' },
          { type: 'CARD',        label: 'Debit Card',     icon: <CreditCard size={22} />, color: 'bg-blue-50 text-blue-600 border-blue-100' },
          { type: 'NET_BANKING', label: 'Net Banking',    icon: <Building size={22} />,  color: 'bg-emerald-50 text-emerald-600 border-emerald-100' },
          { type: 'BILL',        label: 'Bill Pay',       icon: <Wallet size={22} />,    color: 'bg-amber-50 text-amber-600 border-amber-100' },
        ].map(({ label, icon, color }) => (
          <button key={label} onClick={() => setShowModal(true)}
            className={`card p-4 flex flex-col items-center gap-2.5 border hover:shadow-card-lg transition-all hover:-translate-y-0.5 ${color}`}
          >
            {icon}
            <span className="text-xs font-medium">{label}</span>
          </button>
        ))}
      </div>

      {/* Payments list */}
      <div className="card p-6">
        <h3 className="font-semibold text-slate-800 mb-4">Payment History</h3>
        {loading ? (
          <div className="space-y-3">
            {Array.from({ length: 5 }).map((_, i) => <Skeleton key={i} className="h-14 rounded-xl" />)}
          </div>
        ) : error ? (
          <Alert variant="error">{error}</Alert>
        ) : payments.length === 0 ? (
          <EmptyState icon={<Wallet size={36} />} title="No payments yet" description="Your payment history will appear here" />
        ) : (
          <div className="divide-y divide-slate-100">
            {payments.map(p => <PaymentRow key={p.id} p={p} />)}
          </div>
        )}
      </div>

      {/* UPI payment modal */}
      <Modal open={showModal} onClose={() => { setShowModal(false); clearError() }} title="Make a Payment">
        <div className="space-y-4">
          <div>
            <label className="label">From Account</label>
            <select className="input" value={form.fromAccountNumber} onChange={e => setForm(f => ({ ...f, fromAccountNumber: e.target.value }))}>
              <option value="">Select account</option>
              {accounts?.map(a => (
                <option key={a.id} value={a.accountNumber}>
                  {a.accountType} ••••{a.accountNumber.slice(-4)} — {formatCurrency(a.availableBalance)}
                </option>
              ))}
            </select>
          </div>
          <div>
            <label className="label">UPI ID / VPA</label>
            <input className="input font-mono" placeholder="name@upi"
              value={form.upiId} onChange={e => setForm(f => ({ ...f, upiId: e.target.value }))} />
          </div>
          <div>
            <label className="label">Amount (₹)</label>
            <input type="number" className="input" placeholder="0.00" min="1"
              value={form.amount} onChange={e => setForm(f => ({ ...f, amount: e.target.value }))} />
          </div>
          <div>
            <label className="label">Description (optional)</label>
            <input className="input" placeholder="e.g. Groceries"
              value={form.description} onChange={e => setForm(f => ({ ...f, description: e.target.value }))} />
          </div>
          {payErr && <Alert variant="error">{payErr}</Alert>}
          <div className="flex gap-3 pt-2">
            <button onClick={() => setShowModal(false)} className="btn-secondary flex-1">Cancel</button>
            <button onClick={handlePay} disabled={paying || !form.fromAccountNumber || !form.upiId || !form.amount} className="btn-primary flex-1">
              {paying ? <Spinner size={16} /> : 'Pay Now'}
            </button>
          </div>
        </div>
      </Modal>
    </div>
  )
}
