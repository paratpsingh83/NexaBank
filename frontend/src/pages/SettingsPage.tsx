import { useState } from 'react'
import { Shield, Lock, ChevronRight, CheckCircle } from 'lucide-react'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { useAuthStore } from '@/store/auth.store'
import { authService } from '@/services/auth.service'
import { api } from '@/services/api'
import { Alert, Spinner, StatusBadge } from '@/components/ui'

const pwSchema = z.object({
  currentPassword: z.string().min(1, 'Required'),
  newPassword:     z.string().min(8, 'Min 8 characters').regex(/[A-Z]/, 'Need uppercase').regex(/[0-9]/, 'Need number'),
  confirmPassword: z.string(),
}).refine(d => d.newPassword === d.confirmPassword, {
  message: 'Passwords do not match', path: ['confirmPassword'],
})
type PwForm = z.infer<typeof pwSchema>

function ProfileCard() {
  const user       = useAuthStore(s => s.user)
  const updateUser = useAuthStore(s => s.updateUser)
  const [kycLoading, setKycLoading] = useState(false)
  const [kycSuccess, setKycSuccess] = useState(false)
  const [kycErr,     setKycErr]     = useState<string | null>(null)

  const handleKyc = async () => {
    setKycLoading(true)
    setKycErr(null)
    try {
      // Initiate KYC
      await api.post('/users/kyc/initiate')

      // Fetch updated user — KYC should now be VERIFIED
      const updated = await authService.getMe()
      updateUser(updated)
      setKycSuccess(true)
    } catch (e: unknown) {
      setKycErr(
        (e as { response?: { data?: { message?: string } } })?.response?.data?.message
          ?? 'KYC verification failed'
      )
    } finally {
      setKycLoading(false)
    }
  }

  return (
    <div className="card p-6">
      <div className="flex items-center gap-4 mb-5">
        <div className="w-14 h-14 rounded-2xl bg-navy-600 flex items-center justify-center text-white font-display text-xl font-semibold">
          {user?.firstName?.[0]}{user?.lastName?.[0]}
        </div>
        <div>
          <h3 className="font-display text-lg font-semibold text-slate-900">
            {user?.firstName} {user?.lastName}
          </h3>
          <p className="text-sm text-slate-500">{user?.email}</p>
          <div className="flex items-center gap-2 mt-1">
            <StatusBadge status={user?.status ?? 'ACTIVE'} />
            <StatusBadge status={`KYC: ${user?.kycStatus}`} />
          </div>
        </div>
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 text-sm">
        {[
          { label: 'Mobile',       value: user?.phoneNumber },
          { label: 'Role',         value: user?.role },
          { label: 'Member since', value: user?.createdAt
              ? new Date(user.createdAt).toLocaleDateString('en-IN', { year: 'numeric', month: 'long' })
              : '—' },
          { label: 'KYC Status',   value: user?.kycStatus },
        ].map(({ label, value }) => (
          <div key={label} className="bg-slate-50 rounded-xl p-3">
            <p className="text-xs text-slate-400 mb-0.5">{label}</p>
            <p className="font-medium text-slate-800">{value ?? '—'}</p>
          </div>
        ))}
      </div>

      {/* KYC Banner — only show if not verified */}
      {user?.kycStatus !== 'VERIFIED' && !kycSuccess && (
        <div className="mt-4 p-4 rounded-xl bg-amber-50 border border-amber-200">
          <div className="flex items-center justify-between">
            <div>
              <p className="text-sm font-medium text-amber-800">KYC Verification Pending</p>
              <p className="text-xs text-amber-600 mt-0.5">
                Complete KYC to unlock higher transaction limits
              </p>
            </div>
            <button
              onClick={handleKyc}
              disabled={kycLoading}
              className="btn-primary bg-amber-500 hover:bg-amber-600 py-1.5 px-3 text-xs flex items-center gap-1"
            >
              {kycLoading ? <Spinner size={13} /> : <><ChevronRight size={13} /> Verify Now</>}
            </button>
          </div>
          {kycErr && <p className="text-xs text-red-600 mt-2">{kycErr}</p>}
        </div>
      )}

      {/* KYC Verified banner */}
      {(user?.kycStatus === 'VERIFIED' || kycSuccess) && (
        <div className="mt-4 p-4 rounded-xl bg-emerald-50 border border-emerald-200 flex items-center gap-3">
          <CheckCircle size={18} className="text-emerald-600 flex-shrink-0" />
          <div>
            <p className="text-sm font-medium text-emerald-800">KYC Verified ✅</p>
            <p className="text-xs text-emerald-600 mt-0.5">
              Your account is fully verified
            </p>
          </div>
        </div>
      )}
    </div>
  )
}

function ChangePassword() {
  const [success, setSuccess] = useState(false)
  const [apiErr,  setApiErr]  = useState<string | null>(null)

  const { register, handleSubmit, reset, formState: { errors, isSubmitting } } = useForm<PwForm>({
    resolver: zodResolver(pwSchema),
  })

  const onSubmit = async (data: PwForm) => {
    setApiErr(null)
    setSuccess(false)
    try {
      await authService.changePassword(data.currentPassword, data.newPassword)
      setSuccess(true)
      reset()
    } catch (e: unknown) {
      setApiErr(
        (e as { response?: { data?: { message?: string } } })?.response?.data?.message
          ?? 'Failed to change password'
      )
    }
  }

  return (
    <div className="card p-6">
      <div className="flex items-center gap-2 mb-5">
        <Lock size={17} className="text-navy-600" />
        <h3 className="font-semibold text-slate-800">Change Password</h3>
      </div>
      {success && <Alert variant="success" className="mb-4">Password changed successfully!</Alert>}
      {apiErr  && <Alert variant="error"   className="mb-4">{apiErr}</Alert>}
      <form onSubmit={handleSubmit(onSubmit)} className="space-y-4 max-w-md">
        <div>
          <label className="label">Current Password</label>
          <input type="password"
            className={`input ${errors.currentPassword ? 'border-red-400' : ''}`}
            {...register('currentPassword')} />
          {errors.currentPassword && (
            <p className="text-xs text-red-500 mt-1">{errors.currentPassword.message}</p>
          )}
        </div>
        <div>
          <label className="label">New Password</label>
          <input type="password"
            className={`input ${errors.newPassword ? 'border-red-400' : ''}`}
            {...register('newPassword')} />
          {errors.newPassword && (
            <p className="text-xs text-red-500 mt-1">{errors.newPassword.message}</p>
          )}
        </div>
        <div>
          <label className="label">Confirm New Password</label>
          <input type="password"
            className={`input ${errors.confirmPassword ? 'border-red-400' : ''}`}
            {...register('confirmPassword')} />
          {errors.confirmPassword && (
            <p className="text-xs text-red-500 mt-1">{errors.confirmPassword.message}</p>
          )}
        </div>
        <button type="submit" disabled={isSubmitting} className="btn-primary">
          {isSubmitting ? <Spinner size={16} /> : 'Update Password'}
        </button>
      </form>
    </div>
  )
}

function SecuritySettings() {
  const [twoFa,       setTwoFa]       = useState(false)
  const [loginAlerts, setLoginAlerts] = useState(true)
  const [txnAlerts,   setTxnAlerts]   = useState(true)

  return (
    <div className="card p-6">
      <div className="flex items-center gap-2 mb-5">
        <Shield size={17} className="text-navy-600" />
        <h3 className="font-semibold text-slate-800">Security & Notifications</h3>
      </div>
      <div className="space-y-4">
        {[
          { label: 'Two-Factor Authentication', description: 'Require OTP on every login',    value: twoFa,       set: setTwoFa },
          { label: 'Login Alerts',              description: 'Email & SMS on new sign-ins',    value: loginAlerts, set: setLoginAlerts },
          { label: 'Transaction Alerts',        description: 'Notify on every debit/credit',  value: txnAlerts,   set: setTxnAlerts },
        ].map(({ label, description, value, set }) => (
          <div key={label} className="flex items-center justify-between py-3 border-b border-slate-100 last:border-0">
            <div>
              <p className="text-sm font-medium text-slate-800">{label}</p>
              <p className="text-xs text-slate-400 mt-0.5">{description}</p>
            </div>
            <button
              onClick={() => set(v => !v)}
              className={`relative w-11 h-6 rounded-full transition-colors duration-200 ${
                value ? 'bg-navy-600' : 'bg-slate-200'
              }`}
            >
              <span className={`absolute top-0.5 left-0.5 w-5 h-5 bg-white rounded-full shadow transition-transform duration-200 ${
                value ? 'translate-x-5' : ''
              }`} />
            </button>
          </div>
        ))}
      </div>
    </div>
  )
}

export default function SettingsPage() {
  return (
    <div className="space-y-6 animate-fade-in max-w-2xl">
      <div>
        <h2 className="font-display text-xl font-semibold text-slate-900">Settings</h2>
        <p className="text-sm text-slate-500 mt-0.5">Manage your profile and security preferences</p>
      </div>
      <ProfileCard />
      <ChangePassword />
      <SecuritySettings />
    </div>
  )
}
