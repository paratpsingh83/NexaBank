import { useState } from 'react'
import { FileText, Download, RefreshCw, Calendar } from 'lucide-react'
import { useApi, useAsyncAction } from '@/hooks/useApi'
import { statementService } from '@/services/payment.service'
import { accountService } from '@/services/account.service'
import { Alert, Skeleton, StatusBadge, EmptyState, Spinner } from '@/components/ui'
import { formatDate, formatMonthYear } from '@/utils/format'
import type { Statement } from '@/types'

function StatementRow({ s }: { s: Statement }) {
  return (
    <div className="flex items-center gap-4 py-3.5 hover:bg-slate-50 px-3 -mx-3 rounded-xl transition-colors">
      <div className="w-10 h-10 rounded-xl bg-slate-100 flex items-center justify-center flex-shrink-0">
        <FileText size={17} className="text-slate-500" />
      </div>
      <div className="flex-1 min-w-0">
        <p className="text-sm font-medium text-slate-800">{formatMonthYear(s.statementMonth)} Statement</p>
        <p className="text-xs text-slate-400 font-mono">Acc ••••{s.accountNumber.slice(-4)} · Generated {formatDate(s.createdAt)}</p>
      </div>
      <div className="flex items-center gap-3 flex-shrink-0">
        <StatusBadge status={s.status} />
        {s.status === 'COMPLETED' && s.downloadUrl && (
          <a href={s.downloadUrl} target="_blank" rel="noopener noreferrer"
            className="btn-secondary py-1.5 px-3 text-xs flex items-center gap-1.5">
            <Download size={13} /> Download
          </a>
        )}
      </div>
    </div>
  )
}

export default function StatementsPage() {
  const { data: accounts } = useApi(() => accountService.getMyAccounts())
  const { data: statements, loading, error, refetch } = useApi(() => statementService.getMyStatements())
  const { loading: generating, error: genErr, run, clearError } = useAsyncAction()

  const now    = new Date()
  const [year,  setYear]  = useState(String(now.getFullYear()))
  const [month, setMonth] = useState(String(now.getMonth() + 1))
  const [accId, setAccId] = useState('')

  const handleGenerate = async () => {
    const account = accounts?.find(a => a.id === accId) ?? accounts?.[0]
    if (!account) return
    const res = await run(() =>
      statementService.generateStatement(account.id, account.accountNumber, +year, +month)
    )
    if (res) refetch()
  }

  const months = [
    'January','February','March','April','May','June',
    'July','August','September','October','November','December',
  ]

  return (
    <div className="space-y-6 animate-fade-in">
      <div>
        <h2 className="font-display text-xl font-semibold text-slate-900">Statements</h2>
        <p className="text-sm text-slate-500 mt-0.5">Download PDF statements for any month</p>
      </div>

      {/* Generate card */}
      <div className="card p-6">
        <div className="flex items-center gap-2 mb-4">
          <Calendar size={17} className="text-navy-600" />
          <h3 className="font-semibold text-slate-800">Generate Statement</h3>
        </div>
        <div className="grid grid-cols-2 sm:grid-cols-4 gap-3">
          <div>
            <label className="label">Account</label>
            <select className="input" value={accId} onChange={e => setAccId(e.target.value)}>
              <option value="">All / Primary</option>
              {accounts?.map(a => <option key={a.id} value={a.id}>{a.accountType} ••••{a.accountNumber.slice(-4)}</option>)}
            </select>
          </div>
          <div>
            <label className="label">Month</label>
            <select className="input" value={month} onChange={e => setMonth(e.target.value)}>
              {months.map((m, i) => <option key={i} value={String(i + 1)}>{m}</option>)}
            </select>
          </div>
          <div>
            <label className="label">Year</label>
            <select className="input" value={year} onChange={e => setYear(e.target.value)}>
              {[2024, 2025, 2026].map(y => <option key={y} value={String(y)}>{y}</option>)}
            </select>
          </div>
          <div className="flex items-end">
            <button onClick={handleGenerate} disabled={generating} className="btn-primary w-full">
              {generating ? <Spinner size={16} /> : <><RefreshCw size={14} /> Generate</>}
            </button>
          </div>
        </div>
        {genErr && <Alert variant="error" className="mt-3">{genErr}</Alert>}
      </div>

      {/* List */}
      <div className="card p-6">
        <h3 className="font-semibold text-slate-800 mb-4">Statement History</h3>
        {loading ? (
          <div className="space-y-3">
            {Array.from({ length: 4 }).map((_, i) => <Skeleton key={i} className="h-14 rounded-xl" />)}
          </div>
        ) : error ? (
          <Alert variant="error">{error}</Alert>
        ) : (statements?.length ?? 0) === 0 ? (
          <EmptyState icon={<FileText size={36} />} title="No statements yet" description="Generate a statement above to download it as a PDF" />
        ) : (
          <div className="divide-y divide-slate-100">
            {statements?.map(s => <StatementRow key={s.id} s={s} />)}
          </div>
        )}
      </div>
    </div>
  )
}
