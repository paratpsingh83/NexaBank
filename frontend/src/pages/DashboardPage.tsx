import { useMemo } from 'react'
import { Link } from 'react-router-dom'
import { ArrowUpRight, ArrowDownLeft, ArrowLeftRight, TrendingUp, CreditCard, PiggyBank, Plus } from 'lucide-react'
import { AreaChart, Area, XAxis, YAxis, Tooltip, ResponsiveContainer } from 'recharts'
import { useApi } from '@/hooks/useApi'
import { accountService } from '@/services/account.service'
import { transactionService } from '@/services/transaction.service'
import { useAuthStore } from '@/store/auth.store'
import { StatCard, Skeleton, StatusBadge, EmptyState } from '@/components/ui'
import { formatCurrency, formatCompactCurrency, formatRelative, maskAccountNumber } from '@/utils/format'
import type { Transaction } from '@/types'

// Dummy sparkline data — replace with real endpoint
const splineData = [
  { month: 'Oct', balance: 42000 }, { month: 'Nov', balance: 38500 }, { month: 'Dec', balance: 55000 },
  { month: 'Jan', balance: 48200 }, { month: 'Feb', balance: 61000 }, { month: 'Mar', balance: 58400 },
]

function TxnRow({ t }: { t: Transaction }) {
  const isCredit = ['INTEREST_CREDIT', 'REFUND', 'CASH_DEPOSIT'].includes(t.transactionType)
  return (
    <div className="flex items-center gap-4 py-3 hover:bg-slate-50 px-3 -mx-3 rounded-xl transition-colors">
      <div className={`w-9 h-9 rounded-xl flex items-center justify-center flex-shrink-0 ${isCredit ? 'bg-emerald-50 text-emerald-600' : 'bg-red-50 text-red-500'}`}>
        {isCredit ? <ArrowDownLeft size={16} /> : <ArrowUpRight size={16} />}
      </div>
      <div className="flex-1 min-w-0">
        <p className="text-sm font-medium text-slate-800 truncate">{t.description || t.transactionType.replace(/_/g, ' ')}</p>
        <p className="text-xs text-slate-400">{formatRelative(t.createdAt)}</p>
      </div>
      <div className="text-right flex-shrink-0">
        <p className={`text-sm font-mono font-medium ${isCredit ? 'text-emerald-600' : 'text-red-600'}`}>
          {isCredit ? '+' : '−'}{formatCompactCurrency(t.amount)}
        </p>
        <StatusBadge status={t.status} />
      </div>
    </div>
  )
}

export default function DashboardPage() {
  const user     = useAuthStore(s => s.user)
  const { data: accounts, loading: loadingAcc } = useApi(() => accountService.getMyAccounts())

  const primaryAccount = accounts?.[0]
  const { data: txnPage, loading: loadingTxn } = useApi(
    () => primaryAccount
      ? transactionService.getHistory(primaryAccount.accountNumber, 0, 5)
      : Promise.resolve(null),
    [primaryAccount?.accountNumber]
  )

  const totalBalance = useMemo(() => accounts?.reduce((sum, a) => sum + a.balance, 0) ?? 0, [accounts])
  const recentTxns = txnPage?.content ?? []

  return (
    <div className="space-y-6 animate-fade-in">
      {/* Greeting */}
      <div>
        <h2 className="font-display text-2xl font-semibold text-slate-900">
          Good morning, {user?.firstName} 👋
        </h2>
        <p className="text-sm text-slate-500 mt-0.5">Here's your financial overview for today.</p>
      </div>

      {/* Top stats */}
      <div className="grid grid-cols-1 sm:grid-cols-2 xl:grid-cols-4 gap-4">
        {loadingAcc ? (
          Array.from({ length: 4 }).map((_, i) => <Skeleton key={i} className="h-28 rounded-2xl" />)
        ) : (
          <>
            <StatCard label="Total Balance" value={formatCompactCurrency(totalBalance)} sub={`Across ${accounts?.length ?? 0} accounts`} icon={<TrendingUp size={18} />} accent />
            <StatCard label="Available" value={formatCompactCurrency(accounts?.[0]?.availableBalance ?? 0)} sub={maskAccountNumber(accounts?.[0]?.accountNumber ?? '')} icon={<CreditCard size={18} />} />
            <StatCard label="Accounts" value={String(accounts?.length ?? 0)} sub="Active accounts" icon={<CreditCard size={18} />} />
            <StatCard label="This month" value={formatCompactCurrency(recentTxns.reduce((s, t) => s + t.amount, 0))} sub="Transaction volume" icon={<ArrowLeftRight size={18} />} />
          </>
        )}
      </div>

      <div className="grid grid-cols-1 xl:grid-cols-3 gap-6">
        {/* Balance chart */}
        <div className="card p-6 xl:col-span-2">
          <div className="flex items-center justify-between mb-5">
            <div>
              <h3 className="font-semibold text-slate-800">Balance Trend</h3>
              <p className="text-xs text-slate-400 mt-0.5">Last 6 months</p>
            </div>
            <span className="badge-green">+8.4%</span>
          </div>
          <ResponsiveContainer width="100%" height={180}>
            <AreaChart data={splineData}>
              <defs>
                <linearGradient id="balGrad" x1="0" y1="0" x2="0" y2="1">
                  <stop offset="5%" stopColor="#0f1f5c" stopOpacity={0.15} />
                  <stop offset="95%" stopColor="#0f1f5c" stopOpacity={0} />
                </linearGradient>
              </defs>
              <XAxis dataKey="month" tick={{ fontSize: 11, fill: '#94a3b8' }} axisLine={false} tickLine={false} />
              <YAxis tick={{ fontSize: 11, fill: '#94a3b8' }} axisLine={false} tickLine={false} tickFormatter={v => `₹${(v/1000).toFixed(0)}K`} />
              <Tooltip formatter={(v: number) => [formatCurrency(v), 'Balance']} contentStyle={{ borderRadius: 12, border: '1px solid #e2e8f0', fontSize: 12 }} />
              <Area type="monotone" dataKey="balance" stroke="#0f1f5c" strokeWidth={2} fill="url(#balGrad)" dot={false} />
            </AreaChart>
          </ResponsiveContainer>
        </div>

        {/* Quick actions */}
        <div className="card p-6">
          <h3 className="font-semibold text-slate-800 mb-4">Quick Actions</h3>
          <div className="grid grid-cols-2 gap-3">
            {[
              { label: 'Transfer', icon: ArrowLeftRight, to: '/transactions', color: 'bg-navy-50 text-navy-600' },
              { label: 'Pay',      icon: ArrowUpRight,  to: '/payments',     color: 'bg-gold-50 text-gold-600' },
              { label: 'Loan',     icon: PiggyBank,     to: '/loans',        color: 'bg-emerald-50 text-emerald-600' },
              { label: 'Account',  icon: Plus,          to: '/accounts',     color: 'bg-purple-50 text-purple-600' },
            ].map(({ label, icon: Icon, to, color }) => (
              <Link key={label} to={to}
                className="flex flex-col items-center gap-2 p-4 rounded-2xl bg-slate-50 hover:bg-slate-100 transition-colors group"
              >
                <div className={`w-10 h-10 rounded-xl flex items-center justify-center ${color} group-hover:scale-110 transition-transform`}>
                  <Icon size={18} />
                </div>
                <span className="text-xs font-medium text-slate-600">{label}</span>
              </Link>
            ))}
          </div>

          {/* KYC banner */}
          {user?.kycStatus === 'PENDING' && (
            <div className="mt-4 p-3 rounded-xl bg-amber-50 border border-amber-200">
              <p className="text-xs font-medium text-amber-800">Complete KYC to unlock all features</p>
              <Link to="/settings" className="text-xs text-amber-700 underline mt-0.5 block">Verify now →</Link>
            </div>
          )}
        </div>
      </div>

      {/* Recent transactions */}
      <div className="card p-6">
        <div className="flex items-center justify-between mb-4">
          <h3 className="font-semibold text-slate-800">Recent Transactions</h3>
          <Link to="/transactions" className="text-xs text-navy-600 font-medium hover:underline">View all →</Link>
        </div>

        {loadingTxn ? (
          <div className="space-y-3">
            {Array.from({ length: 4 }).map((_, i) => <Skeleton key={i} className="h-12 rounded-xl" />)}
          </div>
        ) : recentTxns.length === 0 ? (
          <EmptyState icon={<ArrowLeftRight size={36} />} title="No transactions yet" description="Your recent transactions will appear here" />
        ) : (
          <div className="divide-y divide-slate-100">
            {recentTxns.map(t => <TxnRow key={t.id} t={t} />)}
          </div>
        )}
      </div>
    </div>
  )
}
