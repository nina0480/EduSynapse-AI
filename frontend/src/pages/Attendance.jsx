import { useEffect, useMemo, useState } from 'react';
import useFetch from '../hooks/useFetch.js';
import { api } from '../services/api.js';
import { useAuth } from '../context/AuthContext.jsx';
import { useToast } from '../context/ToastContext.jsx';
import { canWrite } from '../utils/permissions.js';
import { fmtDate, pctBar, pctTone, todayISO } from '../utils/format.js';
import OptionSelect from '../components/OptionSelect.jsx';
import DataTable from '../components/DataTable.jsx';
import { Badge, Button, ConfirmDialog, EmptyState, ErrorState, Field, LoadingState, PageHeader } from '../components/ui.jsx';

const STATUSES = [
  { v: 'PRESENT', label: 'Present', on: 'bg-emerald-500 text-white' }, { v: 'LATE', label: 'Late', on: 'bg-amber-500 text-black' },
  { v: 'ABSENT', label: 'Absent', on: 'bg-rose-500 text-white' }, { v: 'EXCUSED', label: 'Excused', on: 'bg-sky-500 text-white' },
];
const BRANCHES = { endpoint: '/branches', value: 'id', label: 'name' };

/* ---------------------------- Record attendance ---------------------------- */
function Record() {
  const toast = useToast();
  const [branchId, setBranchId] = useState('');
  const [date, setDate] = useState(todayISO());
  const [marks, setMarks] = useState({});      // studentId -> status
  const [remarks, setRemarks] = useState({});
  const [saving, setSaving] = useState(false);
  const [err, setErr] = useState('');

  const students = useFetch(() => (branchId ? api.get('/students', { branchId, status: 'ACTIVE' }) : Promise.resolve([])), [branchId]);
  const existing = useFetch(() => (branchId && date ? api.get('/attendance', { branchId, from: date, to: date }) : Promise.resolve([])), [branchId, date]);

  // Prefill with already-recorded values so re-submitting edits that day's records.
  useEffect(() => {
    if (!existing.data) return;
    const m = {}, r = {};
    existing.data.forEach((a) => { m[a.studentId] = a.status; if (a.remarks) r[a.studentId] = a.remarks; });
    setMarks(m); setRemarks(r); setErr('');
  }, [existing.data]);

  const list = students.data || [];
  const marked = list.filter((s) => marks[s.id]).length;
  const markAll = (status) => setMarks(Object.fromEntries(list.map((s) => [s.id, status])));

  const save = async () => {
    const records = list.filter((s) => marks[s.id]).map((s) => ({ studentId: s.id, status: marks[s.id], remarks: remarks[s.id] || null }));
    if (!records.length) { setErr('Mark at least one student before saving.'); return; }
    setSaving(true); setErr('');
    try {
      await api.post('/attendance/bulk', { date, records });
      toast.success(`Attendance saved for ${records.length} student${records.length === 1 ? '' : 's'}`);
      existing.reload();
    } catch (e) { setErr(e.message); }
    setSaving(false);
  };

  return (
    <div className="card">
      <div className="flex flex-wrap items-end gap-4 border-b border-navy-line p-4">
        <div className="w-64"><Field label="Branch" required><OptionSelect value={branchId} onChange={setBranchId} source={BRANCHES} placeholder="Select branch" /></Field></div>
        <div className="w-44"><Field label="Date" required><input type="date" className="input" value={date} max={todayISO()} onChange={(e) => setDate(e.target.value)} /></Field></div>
        {branchId && list.length > 0 && (
          <div className="flex flex-wrap gap-2">
            <Button variant="secondary" size="sm" onClick={() => markAll('PRESENT')}>All present</Button>
            <Button variant="ghost" size="sm" onClick={() => { setMarks({}); setRemarks({}); }}>Clear</Button>
          </div>
        )}
      </div>
      {!branchId ? <EmptyState title="Select a branch" hint="Choose a branch and date to list its active students." />
        : students.loading || existing.loading ? <LoadingState />
        : students.error || existing.error ? <ErrorState error={students.error || existing.error} onRetry={() => { students.reload(); existing.reload(); }} />
        : list.length === 0 ? <EmptyState title="No active students in this branch" />
        : (
          <>
            <ul className="divide-y divide-navy-line/60">
              {list.map((s) => (
                <li key={s.id} className="flex flex-wrap items-center gap-3 px-4 py-3">
                  <div className="min-w-[10rem] flex-1"><p className="text-sm font-medium">{s.name}</p><p className="font-mono text-xs text-ink-muted">{s.enrollmentNo}</p></div>
                  <div className="flex gap-1" role="radiogroup" aria-label={`Attendance for ${s.name}`}>
                    {STATUSES.map((o) => (
                      <button key={o.v} type="button" role="radio" aria-checked={marks[s.id] === o.v} onClick={() => setMarks({ ...marks, [s.id]: o.v })}
                        className={`rounded-lg px-3 py-1.5 text-xs font-medium transition ${marks[s.id] === o.v ? o.on : 'bg-navy-raised text-ink-muted hover:text-ink'}`}>{o.label}</button>
                    ))}
                  </div>
                  <input className="input w-44 py-1.5 text-xs" placeholder="Remarks (optional)" maxLength={255} value={remarks[s.id] || ''} onChange={(e) => setRemarks({ ...remarks, [s.id]: e.target.value })} />
                </li>
              ))}
            </ul>
            <div className="flex flex-wrap items-center justify-between gap-3 border-t border-navy-line p-4">
              <p className="text-sm text-ink-muted">{marked} of {list.length} marked{err && <span className="ml-3 text-rose-400" role="alert">{err}</span>}</p>
              <Button onClick={save} loading={saving}>Save attendance</Button>
            </div>
          </>
        )}
    </div>
  );
}

/* ------------------------------ View records ------------------------------ */
function Records({ allowDelete }) {
  const toast = useToast();
  const [f, setF] = useState({ branchId: '', studentId: '', from: '', to: '' });
  const [del, setDel] = useState(null);
  const set = (k) => (v) => setF((s) => ({ ...s, [k]: v, ...(k === 'branchId' ? { studentId: '' } : {}) }));
  const params = useMemo(() => ({ ...f }), [f]);
  const key = JSON.stringify(params);
  const records = useFetch(() => api.get('/attendance', params), [key]);
  const summary = useFetch(() => api.get('/attendance/summary', params), [key]);
  const invalidRange = f.from && f.to && f.from > f.to;

  const remove = async () => {
    setDel((d) => ({ ...d, busy: true }));
    try { await api.del(`/attendance/${del.row.id}`); toast.success('Record deleted'); setDel(null); records.reload(); summary.reload(); }
    catch (e) { setDel((d) => ({ ...d, busy: false, error: e.message })); }
  };

  const columns = [
    { key: 'date', label: 'Date', render: (r) => fmtDate(r.date) },
    { key: 'studentName', label: 'Student', render: (r) => <div><div className="font-medium">{r.studentName}</div><div className="font-mono text-xs text-ink-muted">{r.enrollmentNo}</div></div> },
    { key: 'branchName', label: 'Branch' },
    { key: 'status', label: 'Status', render: (r) => <Badge value={r.status} /> },
    { key: 'remarks', label: 'Remarks', render: (r) => r.remarks || <span className="text-ink-muted">—</span> },
  ];

  return (
    <div className="space-y-4">
      <div className="card flex flex-wrap items-end gap-4 p-4">
        <div className="w-52"><Field label="Branch"><OptionSelect value={f.branchId} onChange={set('branchId')} source={BRANCHES} placeholder="All branches" /></Field></div>
        <div className="w-64"><Field label="Student"><OptionSelect value={f.studentId} onChange={set('studentId')} source={{ endpoint: '/students', params: { branchId: f.branchId || undefined }, value: 'id', label: (s) => `${s.name} (${s.enrollmentNo})` }} placeholder="All students" /></Field></div>
        <div className="w-40"><Field label="From"><input type="date" className="input" value={f.from} onChange={(e) => set('from')(e.target.value)} /></Field></div>
        <div className="w-40"><Field label="To" error={invalidRange ? '“To” must be after “From”' : undefined}><input type="date" className={`input ${invalidRange ? 'input-error' : ''}`} value={f.to} onChange={(e) => set('to')(e.target.value)} /></Field></div>
        <Button variant="ghost" size="sm" onClick={() => setF({ branchId: '', studentId: '', from: '', to: '' })}>Reset</Button>
      </div>

      <section className="card">
        <div className="flex flex-wrap items-center justify-between gap-2 border-b border-navy-line px-5 py-4">
          <h2 className="font-semibold">Attendance percentage</h2>
          {summary.data && <p className="text-sm text-ink-muted">Overall: <span className={`text-lg font-semibold ${pctTone(summary.data.overallPercentage)}`}>{summary.data.overallPercentage}%</span> across {summary.data.totalRecords} records</p>}
        </div>
        {summary.loading && !summary.data ? <LoadingState /> : summary.error ? <ErrorState error={summary.error} onRetry={summary.reload} />
          : summary.data.students.length === 0 ? <EmptyState title="No attendance for these filters" /> : (
            <div className="max-h-80 overflow-y-auto">
              <table className="w-full text-left text-sm"><thead className="sticky top-0 bg-navy-surface text-xs uppercase tracking-wide text-ink-muted"><tr>
                <th className="px-5 py-2.5 font-medium">Student</th><th className="px-3 py-2.5 font-medium">P / L / A / E</th><th className="w-1/3 px-5 py-2.5 font-medium">Attendance</th></tr></thead>
                <tbody>{summary.data.students.map((s) => (
                  <tr key={s.studentId} className="border-t border-navy-line/60">
                    <td className="px-5 py-2.5"><div className="font-medium">{s.studentName}</div><div className="text-xs text-ink-muted">{s.branchName}</div></td>
                    <td className="px-3 py-2.5 font-mono text-xs text-ink-muted">{s.present} / {s.late} / {s.absent} / {s.excused}</td>
                    <td className="px-5 py-2.5"><div className="flex items-center gap-3"><div className="h-2 flex-1 overflow-hidden rounded-full bg-navy-raised"><div className={`h-full ${pctBar(s.percentage)}`} style={{ width: `${s.percentage}%` }} /></div><span className={`w-12 text-right text-xs font-semibold ${pctTone(s.percentage)}`}>{s.percentage}%</span></div></td>
                  </tr>))}</tbody></table>
            </div>)}
      </section>

      <section className="card overflow-hidden">
        <div className="border-b border-navy-line px-5 py-4"><h2 className="font-semibold">Records</h2></div>
        {records.loading && !records.data ? <LoadingState /> : records.error ? <ErrorState error={records.error} onRetry={records.reload} />
          : <DataTable columns={columns} rows={records.data || []} empty={<EmptyState title="No attendance records found" hint="Adjust the filters, or record attendance first." />}
              actions={allowDelete ? (row) => <button className="rounded-lg px-2 py-1 text-xs font-medium text-rose-400 hover:bg-rose-500/10" onClick={() => setDel({ row })}>Delete</button> : undefined} />}
      </section>
      {del && <ConfirmDialog title="Delete attendance record?" message={`${del.row.studentName} on ${fmtDate(del.row.date)} (${del.row.status}) will be removed.`} loading={del.busy} error={del.error} onConfirm={remove} onCancel={() => setDel(null)} />}
    </div>
  );
}

export default function Attendance() {
  const { user } = useAuth();
  const writable = canWrite(user.role, 'attendance');
  const [tab, setTab] = useState(writable ? 'record' : 'records');
  const tabBtn = (id, label) => <button key={id} onClick={() => setTab(id)} className={`rounded-lg px-4 py-2 text-sm font-medium transition ${tab === id ? 'bg-violet text-white' : 'text-ink-muted hover:bg-navy-raised hover:text-ink'}`}>{label}</button>;
  return (
    <div>
      <PageHeader title="Attendance" subtitle={user.role === 'ADMIN' ? 'Record daily attendance and review percentages' : `Record daily attendance and review percentages for ${user.branchName || 'your branch'}`} actions={<div className="flex gap-1 rounded-xl border border-navy-line bg-navy-surface p-1">{writable && tabBtn('record', 'Record')}{tabBtn('records', 'Records & percentages')}</div>} />
      {tab === 'record' && writable ? <Record /> : <Records allowDelete={user.role !== 'FACULTY'} />}
    </div>
  );
}
