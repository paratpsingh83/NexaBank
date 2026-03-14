import { useState } from 'react'
import { ArrowUpRight, ArrowDownLeft, ArrowLeftRight, Send, Search, Filter } from 'lucide-react'
import { useApi, useAsyncAction } from '@/hooks/useApi'
import { accountService } from '@/services/account.service'
import { transactionService } from '@/services/transaction.service'
import { Alert, Modal, Select, Spinner, StatusBadge, EmptyState, Skeleton } from '@/components/ui'
import { formatCurrency, formatDateTime, generateIdempotencyKey } from '@/utils/format'
import type { Transaction } from '@/types'

const TXN_TYPES = [
  { value: 'FUND_TRANSFER', label: 'Fund Transfer (Internal)' },
  { value: 'NEFT',          label: 'NEFT' },
  { value: 'IMPS',          label: 'IMPS' },
]

function TxnRow({ t }: { t: Transaction }) {
  const isCredit = ['INTEREST_CREDIT', 'REFUND', 'CASH_DEPOSIT'].includes(t.transactionType)
  return (
    <tr className="hover:bg-slate-50 transition-colors">
      <td className="px-4 py-3">
        <div className="flex items-center gap-3">
          <div className={`w-8 h-8 rounded-xl flex-shrink-0 flex items-center justify-center ${isCredit ? 'bg-emerald-50 text-emerald-600' : 'bg-red-50 text-red-500'}`}>
            {isCredit ? <ArrowDownLeft size={14} /> : <ArrowUpRight size={14} />}
          </div>
          <div>
            <p className="text-sm font-medium text-slate-800">{t.description || t.transactionType.replace(/_/g, ' ')}</p>
            <p className="text-xs text-slate-400 font-mono">{t.referenceNumber}</p>
          </div>
        </div>
      </td>
      <td className="px-4 py-3 text-xs text-slate-500">{formatDateTime(t.createdAt)}</td>
      <td className="px-4 py-3 text-xs text-slate-500 font-mono">{t.fromAccountNumber}</td>
      <td className="px-4 py-3 text-xs text-slate-500 font-mono">{t.toAccountNumber}</td>
      <td className="px-4 py-3 text-right">
        <span className={`font-mono text-sm font-medium ${isCredit ? 'text-emerald-600' : 'text-red-600'}`}>
          {isCredit ? '+' : '−'}{formatCurrency(t.amount)}
        </span>
      </td>
      <td className="px-4 py-3"><StatusBadge status={t.status} /></td>
    </tr>
  )
}

export default function TransactionsPage() {
  const { data: accounts } = useApi(() => accountService.getMyAccounts())
  const [selectedAcc, setSelectedAcc] = useState('')
  const [page, setPage] = useState(0)

  const accountNum = selectedAcc || accounts?.[0]?.accountNumber || ''
  const { data: txnPage, loading, error, refetch } = useApi(
    () => accountNum ? transactionService.getHistory(accountNum, page, 20) : Promise.resolve(null),
    [accountNum, page]
  )

  const { loading: sending, error: sendErr, run, clearError } = useAsyncAction()
  const [showModal, setShowModal] = useState(false)
  const [form, setForm] = useState({ fromAccountNumber: '', toAccountNumber: '', amount: '', description: '', transactionType: 'FUND_TRANSFER' })
  const [search, setSearch] = useState('')

  const handleTransfer = async () => {
    const res = await run(() => transactionService.fundTransfer({
      ...form,
      amount: parseFloat(form.amount),
      idempotencyKey: generateIdempotencyKey(),
    }))
    if (res) { setShowModal(false); refetch() }
  }

  const transactions = txnPage?.content ?? []
  const filtered = search
    ? transactions.filter(t =>
        t.referenceNumber.toLowerCase().includes(search.toLowerCase()) ||
        t.description?.toLowerCase().includes(search.toLowerCase())
      )
    : transactions

  return (
    <div className="space-y-6 animate-fade-in">
      <div className="flex items-center justify-between flex-wrap gap-3">
        <div>
          <h2 className="font-display text-xl font-semibold text-slate-900">Transactions</h2>
          <p className="text-sm text-slate-500 mt-0.5">{txnPage?.totalElements ?? 0} total</p>
        </div>
        <button onClick={() => { setShowModal(true); setForm(f => ({ ...f, fromAccountNumber: accountNum })) }} className="btn-primary">
          <Send size={15} /> New Transfer
        </button>
      </div>

      {/* Filters bar */}
      <div className="card p-4 flex items-center gap-3 flex-wrap">
        <div className="relative flex-1 min-w-[200px]">
          <Search size={14} className="absolute left-3 top-1/2 -translate-y-1/2 text-slate-400" />
          <input value={search} onChange={e => setSearch(e.target.value)}
            className="input pl-9 py-2 text-xs w-full" placeholder="Search by reference or description..." />
        </div>
        <select
          value={selectedAcc}
          onChange={e => { setSelectedAcc(e.target.value); setPage(0) }}
          className="input py-2 text-xs w-auto min-w-[180px]"
        >
          {accounts?.map(a => (
            <option key={a.id} value={a.accountNumber}>{a.accountType} — {a.accountNumber.slice(-4)}</option>
          ))}
        </select>
        <div className="flex items-center gap-1 text-xs text-slate-500">
          <Filter size={13} /> Filter
        </div>
      </div>

      {/* Table */}
      <div className="card overflow-hidden">
        {loading ? (
          <div className="p-6 space-y-3">
            {Array.from({ length: 6 }).map((_, i) => <Skeleton key={i} className="h-12 rounded-xl" />)}
          </div>
        ) : error ? (
          <Alert variant="error" className="m-4">{error}</Alert>
        ) : filtered.length === 0 ? (
          <EmptyState icon={<ArrowLeftRight size={36} />} title="No transactions found" description="Try adjusting the search or account filter" />
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-left">
              <thead>
                <tr className="border-b border-slate-100 bg-slate-50">
                  {['Transaction', 'Date & Time', 'From', 'To', 'Amount', 'Status'].map(h => (
                    <th key={h} className="px-4 py-3 text-xs font-semibold text-slate-500 uppercase tracking-wider">{h}</th>
                  ))}
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-50">
                {filtered.map(t => <TxnRow key={t.id} t={t} />)}
              </tbody>
            </table>
          </div>
        )}

        {/* Pagination */}
        {txnPage && txnPage.totalPages > 1 && (
          <div className="flex items-center justify-between px-4 py-3 border-t border-slate-100">
            <p className="text-xs text-slate-500">Page {txnPage.number + 1} of {txnPage.totalPages}</p>
            <div className="flex gap-2">
              <button disabled={page === 0} onClick={() => setPage(p => p - 1)} className="btn-secondary text-xs py-1.5 px-3 disabled:opacity-40">Prev</button>
              <button disabled={page >= txnPage.totalPages - 1} onClick={() => setPage(p => p + 1)} className="btn-secondary text-xs py-1.5 px-3 disabled:opacity-40">Next</button>
            </div>
          </div>
        )}
      </div>

      {/* Transfer modal */}
      <Modal open={showModal} onClose={() => { setShowModal(false); clearError() }} title="New Fund Transfer">
        <div className="space-y-4">
          <Select label="From Account" value={form.fromAccountNumber} onChange={e => setForm(f => ({ ...f, fromAccountNumber: e.target.value }))}
            options={accounts?.map(a => ({ value: a.accountNumber, label: `${a.accountType} ••••${a.accountNumber.slice(-4)} — ${formatCurrency(a.availableBalance)}` })) ?? []} />
          <div>
            <label className="label">To Account Number</label>
            <input className="input font-mono" placeholder="16-digit account number"
              value={form.toAccountNumber} onChange={e => setForm(f => ({ ...f, toAccountNumber: e.target.value }))} />
          </div>
          <div>
            <label className="label">Amount (₹)</label>
            <input type="number" className="input" placeholder="0.00" min="1"
              value={form.amount} onChange={e => setForm(f => ({ ...f, amount: e.target.value }))} />
          </div>
          <Select label="Transfer Type" value={form.transactionType} onChange={e => setForm(f => ({ ...f, transactionType: e.target.value }))} options={TXN_TYPES} />
          <div>
            <label className="label">Description (optional)</label>
            <input className="input" placeholder="e.g. Rent payment"
              value={form.description} onChange={e => setForm(f => ({ ...f, description: e.target.value }))} />
          </div>
          {sendErr && <Alert variant="error">{sendErr}</Alert>}
          <div className="flex gap-3 pt-2">
            <button onClick={() => setShowModal(false)} className="btn-secondary flex-1">Cancel</button>
            <button onClick={handleTransfer} disabled={sending || !form.fromAccountNumber || !form.toAccountNumber || !form.amount} className="btn-primary flex-1">
              {sending ? <Spinner size={16} /> : 'Transfer Now'}
            </button>
          </div>
        </div>
      </Modal>
    </div>
  )
}
