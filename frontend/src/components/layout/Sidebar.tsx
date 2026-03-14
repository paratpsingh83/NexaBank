import { NavLink, useNavigate } from 'react-router-dom'
import {
  LayoutDashboard, CreditCard, ArrowLeftRight, Wallet,
  PiggyBank, FileText, Settings, LogOut, Building2, ChevronRight,
} from 'lucide-react'
import { clsx } from 'clsx'
import { useAuthStore } from '@/store/auth.store'
import { authService } from '@/services/auth.service'

const NAV = [
  { to: '/dashboard',     icon: LayoutDashboard, label: 'Dashboard' },
  { to: '/accounts',      icon: CreditCard,       label: 'Accounts' },
  { to: '/transactions',  icon: ArrowLeftRight,   label: 'Transactions' },
  { to: '/payments',      icon: Wallet,           label: 'Payments' },
  { to: '/loans',         icon: PiggyBank,        label: 'Loans' },
  { to: '/statements',    icon: FileText,         label: 'Statements' },
]

export default function Sidebar() {
  const { user, logout } = useAuthStore()
  const navigate = useNavigate()

  const handleLogout = async () => {
    try { await authService.logout() } catch { /* ignore */ }
    logout()
    navigate('/login')
  }

  return (
    <aside className="w-64 h-screen bg-navy-800 flex flex-col flex-shrink-0 sticky top-0">
      {/* Logo */}
      <div className="flex items-center gap-3 px-6 py-5 border-b border-white/10">
        <div className="w-8 h-8 rounded-lg bg-gold-500 flex items-center justify-center">
          <Building2 size={16} className="text-navy-900" />
        </div>
        <span className="font-display text-white font-semibold text-lg tracking-tight">NexaBank</span>
      </div>

      {/* Nav */}
      <nav className="flex-1 px-3 py-4 space-y-0.5 overflow-y-auto">
        {NAV.map(({ to, icon: Icon, label }) => (
          <NavLink
            key={to}
            to={to}
            className={({ isActive }) =>
              clsx(
                'flex items-center gap-3 px-3 py-2.5 rounded-xl text-sm font-medium transition-all duration-150 group',
                isActive
                  ? 'bg-white/10 text-white'
                  : 'text-navy-300 hover:text-white hover:bg-white/5'
              )
            }
          >
            {({ isActive }) => (
              <>
                <Icon size={17} />
                <span className="flex-1">{label}</span>
                {isActive && <ChevronRight size={14} className="opacity-50" />}
              </>
            )}
          </NavLink>
        ))}
      </nav>

      {/* Bottom: user + settings */}
      <div className="border-t border-white/10 p-3 space-y-0.5">
        <NavLink
          to="/settings"
          className={({ isActive }) =>
            clsx(
              'flex items-center gap-3 px-3 py-2.5 rounded-xl text-sm font-medium transition-all',
              isActive ? 'bg-white/10 text-white' : 'text-navy-300 hover:text-white hover:bg-white/5'
            )
          }
        >
          <Settings size={17} /> Settings
        </NavLink>

        <div className="flex items-center gap-3 px-3 py-2.5 rounded-xl mt-1">
          <div className="w-8 h-8 rounded-full bg-gold-500/20 border border-gold-500/30 flex items-center justify-center flex-shrink-0">
            <span className="text-gold-400 font-semibold text-xs">
              {user?.firstName?.[0]}{user?.lastName?.[0]}
            </span>
          </div>
          <div className="flex-1 min-w-0">
            <p className="text-white text-xs font-medium truncate">{user?.firstName} {user?.lastName}</p>
            <p className="text-navy-400 text-xs truncate">{user?.email}</p>
          </div>
          <button onClick={handleLogout} className="text-navy-400 hover:text-red-400 transition-colors p-1" title="Logout">
            <LogOut size={15} />
          </button>
        </div>
      </div>
    </aside>
  )
}
