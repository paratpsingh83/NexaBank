import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { Building2, Eye, EyeOff, ShieldCheck, ChevronRight, ChevronLeft } from 'lucide-react'
import { authService } from '@/services/auth.service'
import { useAuthStore } from '@/store/auth.store'
import { Alert, Spinner } from '@/components/ui'

const schema = z.object({
  firstName:   z.string().min(2, 'Min 2 characters'),
  lastName:    z.string().min(2, 'Min 2 characters'),
  email:       z.string().email('Invalid email'),
  password:    z.string().min(8, 'Min 8 characters').regex(/[A-Z]/, 'Need uppercase').regex(/[0-9]/, 'Need a number'),
  phoneNumber: z.string().regex(/^[6-9]\d{9}$/, 'Enter valid 10-digit mobile number'),
  dateOfBirth: z.string().min(1, 'Required'),
  panNumber:   z.string().regex(/^[A-Z]{5}[0-9]{4}[A-Z]$/, 'Invalid PAN (e.g. ABCDE1234F)'),
  aadharNumber:z.string().regex(/^\d{12}$/, 'Enter 12-digit Aadhar number'),
})
type FormData = z.infer<typeof schema>

const STEPS = ['Personal Details', 'Identity & Security']

export default function RegisterPage() {
  const navigate   = useNavigate()
  const setAuth    = useAuthStore(s => s.setAuth)
  const [step, setStep]   = useState(0)
  const [showPw, setShowPw] = useState(false)
  const [apiErr, setApiErr] = useState<string | null>(null)

  const { register, handleSubmit, trigger, formState: { errors, isSubmitting } } = useForm<FormData>({
    resolver: zodResolver(schema), mode: 'onTouched',
  })

  const nextStep = async () => {
    const fields: (keyof FormData)[] = step === 0
      ? ['firstName', 'lastName', 'email', 'password', 'phoneNumber']
      : ['dateOfBirth', 'panNumber', 'aadharNumber']
    const ok = await trigger(fields)
    if (ok) setStep(s => s + 1)
  }

  const onSubmit = async (data: FormData) => {
    setApiErr(null)
    try {
      const res = await authService.register(data)
      setAuth(res.user, res.accessToken, res.refreshToken)
      navigate('/dashboard')
    } catch (e: unknown) {
      setApiErr((e as { response?: { data?: { message?: string } } })?.response?.data?.message ?? 'Registration failed')
    }
  }

  return (
    <div className="min-h-screen bg-gradient-to-br from-navy-900 via-navy-800 to-navy-600 flex items-center justify-center p-4">
      <div className="absolute inset-0 opacity-5" style={{
        backgroundImage: 'radial-gradient(circle at 2px 2px, white 1px, transparent 0)',
        backgroundSize: '40px 40px',
      }} />

      <div className="relative w-full max-w-md animate-slide-up">
        <div className="text-center mb-8">
          <div className="inline-flex items-center justify-center w-14 h-14 rounded-2xl bg-gold-500 mb-4 shadow-lg">
            <Building2 size={26} className="text-navy-900" />
          </div>
          <h1 className="font-display text-3xl font-semibold text-white mb-1">NexaBank</h1>
          <p className="text-navy-300 text-sm">Open your account in minutes</p>
        </div>

        <div className="bg-white rounded-3xl shadow-card-lg p-8">
          {/* Progress */}
          <div className="flex items-center gap-2 mb-6">
            {STEPS.map((s, i) => (
              <div key={i} className="flex items-center gap-2 flex-1">
                <div className={`w-6 h-6 rounded-full flex items-center justify-center text-xs font-semibold transition-colors ${
                  i < step ? 'bg-emerald-500 text-white' : i === step ? 'bg-navy-600 text-white' : 'bg-slate-100 text-slate-400'
                }`}>{i < step ? '✓' : i + 1}</div>
                <span className={`text-xs font-medium flex-1 ${i === step ? 'text-slate-700' : 'text-slate-400'}`}>{s}</span>
                {i < STEPS.length - 1 && <div className={`h-px flex-1 ${i < step ? 'bg-emerald-400' : 'bg-slate-200'}`} />}
              </div>
            ))}
          </div>

          {apiErr && <Alert variant="error" className="mb-4">{apiErr}</Alert>}

          <form onSubmit={handleSubmit(onSubmit)}>
            {step === 0 && (
              <div className="space-y-4 animate-fade-in">
                <div className="grid grid-cols-2 gap-3">
                  <div>
                    <label className="label">First name</label>
                    <input className={`input ${errors.firstName ? 'border-red-400' : ''}`} placeholder="Rahul" {...register('firstName')} />
                    {errors.firstName && <p className="text-xs text-red-500 mt-1">{errors.firstName.message}</p>}
                  </div>
                  <div>
                    <label className="label">Last name</label>
                    <input className={`input ${errors.lastName ? 'border-red-400' : ''}`} placeholder="Sharma" {...register('lastName')} />
                    {errors.lastName && <p className="text-xs text-red-500 mt-1">{errors.lastName.message}</p>}
                  </div>
                </div>
                <div>
                  <label className="label">Email address</label>
                  <input type="email" className={`input ${errors.email ? 'border-red-400' : ''}`} placeholder="rahul@example.com" {...register('email')} />
                  {errors.email && <p className="text-xs text-red-500 mt-1">{errors.email.message}</p>}
                </div>
                <div>
                  <label className="label">Mobile number</label>
                  <input type="tel" className={`input ${errors.phoneNumber ? 'border-red-400' : ''}`} placeholder="9876543210" maxLength={10} {...register('phoneNumber')} />
                  {errors.phoneNumber && <p className="text-xs text-red-500 mt-1">{errors.phoneNumber.message}</p>}
                </div>
                <div>
                  <label className="label">Password</label>
                  <div className="relative">
                    <input type={showPw ? 'text' : 'password'} className={`input pr-10 ${errors.password ? 'border-red-400' : ''}`} placeholder="Min 8 chars, 1 uppercase, 1 number" {...register('password')} />
                    <button type="button" onClick={() => setShowPw(p => !p)} className="absolute right-3 top-1/2 -translate-y-1/2 text-slate-400 hover:text-slate-600">
                      {showPw ? <EyeOff size={15} /> : <Eye size={15} />}
                    </button>
                  </div>
                  {errors.password && <p className="text-xs text-red-500 mt-1">{errors.password.message}</p>}
                </div>
                <button type="button" onClick={nextStep} className="btn-primary w-full py-3 mt-2">
                  Continue <ChevronRight size={16} />
                </button>
              </div>
            )}

            {step === 1 && (
              <div className="space-y-4 animate-fade-in">
                <div>
                  <label className="label">Date of birth</label>
                  <input type="date" className={`input ${errors.dateOfBirth ? 'border-red-400' : ''}`} {...register('dateOfBirth')} />
                  {errors.dateOfBirth && <p className="text-xs text-red-500 mt-1">{errors.dateOfBirth.message}</p>}
                </div>
                <div>
                  <label className="label">PAN Number</label>
                  <input className={`input uppercase tracking-widest font-mono ${errors.panNumber ? 'border-red-400' : ''}`} placeholder="ABCDE1234F" maxLength={10} style={{ textTransform: 'uppercase' }} {...register('panNumber')} />
                  {errors.panNumber && <p className="text-xs text-red-500 mt-1">{errors.panNumber.message}</p>}
                </div>
                <div>
                  <label className="label">Aadhar Number</label>
                  <input className={`input font-mono tracking-widest ${errors.aadharNumber ? 'border-red-400' : ''}`} placeholder="xxxx xxxx xxxx" maxLength={12} {...register('aadharNumber')} />
                  {errors.aadharNumber && <p className="text-xs text-red-500 mt-1">{errors.aadharNumber.message}</p>}
                </div>
                <div className="flex gap-3 mt-2">
                  <button type="button" onClick={() => setStep(0)} className="btn-secondary flex-1 py-3">
                    <ChevronLeft size={16} /> Back
                  </button>
                  <button type="submit" disabled={isSubmitting} className="btn-primary flex-1 py-3">
                    {isSubmitting ? <Spinner size={16} /> : 'Open Account'}
                  </button>
                </div>
              </div>
            )}
          </form>

          <div className="mt-6 pt-6 border-t border-slate-100 text-center">
            <p className="text-sm text-slate-500">
              Already a customer?{' '}
              <Link to="/login" className="text-navy-600 font-medium hover:underline">Sign in</Link>
            </p>
          </div>
        </div>

        <div className="flex items-center justify-center gap-2 mt-5 text-navy-400 text-xs">
          <ShieldCheck size={13} />
          <span>Your data is encrypted and secure</span>
        </div>
      </div>
    </div>
  )
}
