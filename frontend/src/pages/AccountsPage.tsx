import { useState } from 'react'
import { CreditCard, Eye, EyeOff, Plus, TrendingUp, Lock, Unlock } from 'lucide-react'
import { useApi, useAsyncAction } from '@/hooks/useApi'
import { accountService } from '@/services/account.service'
import { Skeleton, Alert, Modal, Select, Spinner, StatusBadge, EmptyState } from '@/components/ui'
import { formatCurrency, maskAccountNumber, formatDate } from '@/utils/format'
import type { Account } from '@/types'

function AccountCard({ account }: { account: Account }) {
  const [showNum, setShowNum] = useState(false)
  const num = showNum ? account.accountNumber : maskAccountNumber(account.accountNumber)

  const typeColors: Record<string, string> = {
    SAVINGS: 'from-navy-800 to-navy-600',
    CURRENT: 'from-slate-800 to-slate-600',
    FIXED_DEPOSIT: 'from-amber-700 to-amber-500',
  }

  return (
    <div className={`relative rounded-3xl bg-gradient-to-br ${typeColors[account.accountType] ?? 'from-navy-800 to-navy-600'} p-6 text-white overflow-hidden shadow-card-lg`}>
      {/* Decorative circles */}
      <div className="absolute -right-8 -top-8 w-40 h-40 rounded-full bg-white/5" />
      <div className="absolute -right-2 top-12 w-24 h-24 rounded-full bg-white/5" />

      <div className="relative">
        <div className="flex items-center justify-between mb-8">
          <div>
            <p className="text-white/60 text-xs font-medium uppercase tracking-wider">{account.accountType.replace('_', ' ')}</p>
            <p className="text-white font-semibold mt-0.5">NexaBank</p>
          </div>
          <div className="w-10 h-10 rounded-xl bg-white/10 flex items-center justify-center">
            <CreditCard size={18} />
          </div>
        </div>

        <div className="mb-6">
          <p className="text-white/60 text-xs mb-1">Account Number</p>
          <div className="flex items-center gap-2">
            <p className="font-mono text-lg tracking-widest">{num}</p>
            <button onClick={() => setShowNum(s => !s)} className="text-white/50 hover:text-white transition-colors">
              {showNum ? <EyeOff size={14} /> : <Eye size={14} />}
            </button>
          </div>
        </div>

        <div className="flex items-end justify-between">
          <div>
            <p className="text-white/60 text-xs mb-0.5">Available Balance</p>
            <p className="text-2xl font-display font-semibold">{formatCurrency(account.availableBalance)}</p>
          </div>
          <StatusBadge status={account.status} />
        </div>
      </div>
    </div>
  )
}

function AccountDetail({ account }: { account: Account }) {
  return (
    <div className="card p-5">
      <div className="flex items-center gap-3 mb-4">
        <div className="w-9 h-9 rounded-xl bg-navy-50 flex items-center justify-center">
          <TrendingUp size={16} className="text-navy-600" />
        </div>
        <div>
          <p className="text-sm font-semibold text-slate-800">{account.accountType.replace('_', ' ')}</p>
          <p className="text-xs text-slate-400 font-mono">{maskAccountNumber(account.accountNumber)}</p>
        </div>
        <div className="ml-auto">
          <StatusBadge status={account.status} />
        </div>
      </div>
      <div className="grid grid-cols-2 gap-3 text-sm">
        <div className="bg-slate-50 rounded-xl p-3">
          <p className="text-xs text-slate-400 mb-0.5">Total Balance</p>
          <p className="font-semibold text-slate-900">{formatCurrency(account.balance)}</p>
        </div>
        <div className="bg-slate-50 rounded-xl p-3">
          <p className="text-xs text-slate-400 mb-0.5">Available</p>
          <p className="font-semibold text-slate-900">{formatCurrency(account.availableBalance)}</p>
        </div>
        <div className="bg-slate-50 rounded-xl p-3 col-span-2">
          <p className="text-xs text-slate-400 mb-0.5">Opened on</p>
          <p className="font-semibold text-slate-900">{formatDate(account.createdAt)}</p>
        </div>
      </div>
    </div>
  )
}

export default function AccountsPage() {
  const { data: accounts, loading, error, refetch } = useApi(() => accountService.getMyAccounts())
  const { loading: creating, error: createErr, run, clearError } = useAsyncAction()
  const [showModal, setShowModal] = useState(false)
  const [accountType, setAccountType] = useState('SAVINGS')

  const handleCreate = async () => {
    const acc = await run(() => accountService.createAccount(accountType))
    if (acc) { setShowModal(false); refetch() }
  }

  if (loading) return (
    <div className="space-y-6">
      <Skeleton className="h-8 w-48 rounded-xl" />
      <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
        {[1, 2].map(i => <Skeleton key={i} className="h-52 rounded-3xl" />)}
      </div>
    </div>
  )

  if (error) return <Alert variant="error">{error}</Alert>

  return (
    <div className="space-y-6 animate-fade-in">
      <div className="flex items-center justify-between">
        <div>
          <h2 className="font-display text-xl font-semibold text-slate-900">My Accounts</h2>
          <p className="text-sm text-slate-500 mt-0.5">{accounts?.length ?? 0} accounts</p>
        </div>
        <button onClick={() => setShowModal(true)} className="btn-primary">
          <Plus size={16} /> New Account
        </button>
      </div>

      {/* Cards */}
      {accounts?.length === 0 ? (
        <EmptyState icon={<CreditCard size={40} />} title="No accounts yet" description="Open your first account to get started" />
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 gap-5">
          {accounts?.map(acc => (
            <div key={acc.id} className="space-y-4">
              <AccountCard account={acc} />
              <AccountDetail account={acc} />
            </div>
          ))}
        </div>
      )}

      {/* Create modal */}
      <Modal open={showModal} onClose={() => { setShowModal(false); clearError() }} title="Open New Account">
        <div className="space-y-4">
          <Select
            label="Account Type"
            value={accountType}
            onChange={e => setAccountType(e.target.value)}
            options={[
              { value: 'SAVINGS', label: 'Savings Account' },
              { value: 'CURRENT', label: 'Current Account' },
              { value: 'FIXED_DEPOSIT', label: 'Fixed Deposit' },
            ]}
          />
          <div className="bg-slate-50 rounded-xl p-4 text-sm text-slate-600 space-y-1">
            {accountType === 'SAVINGS' && <p>✦ 3.5% p.a. interest · Zero balance maintained</p>}
            {accountType === 'CURRENT' && <p>✦ No interest · Unlimited transactions</p>}
            {accountType === 'FIXED_DEPOSIT' && <p>✦ Up to 7.1% p.a. · Min ₹10,000</p>}
          </div>
          {createErr && <Alert variant="error">{createErr}</Alert>}
          <div className="flex gap-3 pt-2">
            <button onClick={() => setShowModal(false)} className="btn-secondary flex-1">Cancel</button>
            <button onClick={handleCreate} disabled={creating} className="btn-primary flex-1">
              {creating ? <Spinner size={16} /> : 'Open Account'}
            </button>
          </div>
        </div>
      </Modal>
    </div>
  )
}
