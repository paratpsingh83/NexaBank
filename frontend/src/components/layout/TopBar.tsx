import { useLocation } from 'react-router-dom'
import { Bell, Search } from 'lucide-react'
import { useAuthStore } from '@/store/auth.store'
import { StatusBadge } from '@/components/ui'

const PAGE_TITLES: Record<string, string> = {
  '/dashboard':    'Dashboard',
  '/accounts':     'Accounts',
  '/transactions': 'Transactions',
  '/payments':     'Payments',
  '/loans':        'Loans',
  '/statements':   'Statements',
  '/settings':     'Settings',
}

export default function TopBar() {
  const { pathname } = useLocation()
  const { user } = useAuthStore()

  const title = PAGE_TITLES[pathname] ?? 'NexaBank'

  return (
    <header className="h-16 bg-white border-b border-slate-100 flex items-center justify-between px-6 flex-shrink-0">
      <div className="flex items-center gap-4">
        <h1 className="font-display text-xl font-semibold text-slate-900">{title}</h1>
        {user?.kycStatus === 'PENDING' && (
          <span className="badge-yellow text-xs">KYC Pending</span>
        )}
      </div>

      <div className="flex items-center gap-3">
        {/* Search */}
        <div className="relative hidden md:block">
          <Search size={15} className="absolute left-3 top-1/2 -translate-y-1/2 text-slate-400" />
          <input
            type="text"
            placeholder="Search transactions..."
            className="input pl-9 py-2 text-xs w-56"
          />
        </div>

        {/* Notifications */}
        <button className="relative p-2 rounded-xl hover:bg-slate-100 transition-colors">
          <Bell size={18} className="text-slate-500" />
          <span className="absolute top-1.5 right-1.5 w-2 h-2 bg-red-500 rounded-full" />
        </button>

        {/* KYC status chip */}
        {user && (
          <div className="hidden md:flex items-center gap-2 px-3 py-1.5 rounded-xl bg-slate-50 border border-slate-200">
            <div className="w-1.5 h-1.5 rounded-full bg-emerald-500" />
            <span className="text-xs text-slate-600 font-medium">{user.firstName}</span>
            <StatusBadge status={user.kycStatus} />
          </div>
        )}
      </div>
    </header>
  )
}
