import { Bar, BarChart, CartesianGrid, Cell, Legend, Line, LineChart, Pie, PieChart, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts';
import useFetch from '../hooks/useFetch.js';
import { api } from '../services/api.js';
import { ErrorState, LoadingState, PageHeader, EmptyState } from '../components/ui.jsx';
import { fmtDateTime, pctBar, pctTone } from '../utils/format.js';
import { useAuth } from '../context/AuthContext.jsx';

const C = { violet: '#7C3AED', cyan: '#06B6D4', emerald: '#10B981', amber: '#F59E0B', rose: '#F43F5E', sky: '#38BDF8', grid: '#2A3650', axis: '#94A3B8' };
const tip = { contentStyle: { background: '#182033', border: '1px solid #2A3650', borderRadius: 12, color: '#F8FAFC', fontSize: 12 }, cursor: { fill: 'rgba(124,58,237,.08)' } };

function StatCard({ label, value, icon, tone }) {
  return (
    <div className="card relative overflow-hidden p-5">
      <div className={`absolute -right-6 -top-6 h-24 w-24 rounded-full opacity-20 blur-2xl ${tone}`} />
      <div className="flex items-center justify-between">
        <p className="text-sm text-ink-muted">{label}</p>
        <span className="flex h-9 w-9 items-center justify-center rounded-xl bg-navy-raised text-lg">{icon}</span>
      </div>
      <p className="mt-3 text-3xl font-semibold tracking-tight">{value}</p>
    </div>
  );
}

const Panel = ({ title, subtitle, children, className = '' }) => (
  <section className={`card p-5 ${className}`}>
    <h2 className="font-semibold">{title}</h2>
    {subtitle && <p className="mb-4 text-xs text-ink-muted">{subtitle}</p>}
    {!subtitle && <div className="mb-4" />}
    {children}
  </section>
);

export default function Dashboard() {
  const { user } = useAuth();
  const isAdmin = user.role === 'ADMIN';
  const { data, loading, error, reload } = useFetch(() => api.get('/dashboard/stats'), []);
  if (loading && !data) return <LoadingState label="Loading dashboard…" />;
  if (error) return <ErrorState error={error} onRetry={reload} />;

  const { attendanceOverview: att, branchDistribution: dist, branchPerformance: perf, recentActivities: acts } = data;
  const mix = [
    { name: 'Present', value: att.present, color: C.emerald }, { name: 'Late', value: att.late, color: C.amber },
    { name: 'Absent', value: att.absent, color: C.rose }, { name: 'Excused', value: att.excused, color: C.sky },
  ].filter((m) => m.value > 0);
  const trend = att.trend.map((d) => ({ ...d, label: new Date(d.date + 'T00:00:00').toLocaleDateString('en-IN', { day: '2-digit', month: 'short' }) }));
  const short = (n) => (n.length > 14 ? n.replace('EduSynapse ', '') : n);

  return (
    <div>
      <PageHeader title={isAdmin ? 'Dashboard' : 'Branch Dashboard'} subtitle={isAdmin ? 'Network-wide overview across all franchise branches' : `Overview of ${user.branchName || 'your branch'}`} />
      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-4">
        <StatCard label="Total branches" value={data.totalBranches} icon="🏢" tone="bg-violet" />
        <StatCard label="Total students" value={data.totalStudents} icon="🎓" tone="bg-cyan" />
        <StatCard label="Total faculty" value={data.totalFaculty} icon="👩‍🏫" tone="bg-emerald-500" />
        <StatCard label="Active courses" value={data.activeCourses} icon="📚" tone="bg-amber-500" />
      </div>

      <div className="mt-4 grid grid-cols-1 gap-4 xl:grid-cols-5">
        <Panel title="Branch-wise student distribution" subtitle="Students and faculty per branch" className="xl:col-span-3">
          {dist.length === 0 ? <EmptyState title="No branches yet" /> : (
            <div className="h-72"><ResponsiveContainer>
              <BarChart data={dist.map((d) => ({ ...d, name: short(d.branchName) }))}>
                <CartesianGrid stroke={C.grid} strokeDasharray="3 3" vertical={false} />
                <XAxis dataKey="name" stroke={C.axis} fontSize={11} tickLine={false} />
                <YAxis stroke={C.axis} fontSize={11} allowDecimals={false} tickLine={false} axisLine={false} />
                <Tooltip {...tip} /><Legend wrapperStyle={{ fontSize: 12 }} />
                <Bar dataKey="students" name="Students" fill={C.violet} radius={[6, 6, 0, 0]} />
                <Bar dataKey="faculty" name="Faculty" fill={C.cyan} radius={[6, 6, 0, 0]} />
              </BarChart></ResponsiveContainer></div>
          )}
        </Panel>

        <Panel title="Attendance overview" subtitle={`Last 14 days · overall ${att.overallPercentage}%`} className="xl:col-span-2">
          {mix.length === 0 ? <EmptyState title="No attendance recorded" hint="Record attendance to see the breakdown." /> : (
            <div className="h-72"><ResponsiveContainer>
              <PieChart>
                <Pie data={mix} dataKey="value" nameKey="name" innerRadius={60} outerRadius={95} paddingAngle={3} stroke="none">
                  {mix.map((m) => <Cell key={m.name} fill={m.color} />)}
                </Pie>
                <Tooltip {...tip} /><Legend wrapperStyle={{ fontSize: 12 }} />
              </PieChart></ResponsiveContainer></div>
          )}
        </Panel>
      </div>

      <div className="mt-4 grid grid-cols-1 gap-4 xl:grid-cols-2">
        <Panel title="Daily attendance rate" subtitle="Present + late as a share of marked students (excused excluded)">
          {trend.length === 0 ? <EmptyState title="No attendance recorded" /> : (
            <div className="h-64"><ResponsiveContainer>
              <LineChart data={trend}>
                <CartesianGrid stroke={C.grid} strokeDasharray="3 3" vertical={false} />
                <XAxis dataKey="label" stroke={C.axis} fontSize={11} tickLine={false} />
                <YAxis stroke={C.axis} fontSize={11} domain={[0, 100]} unit="%" tickLine={false} axisLine={false} />
                <Tooltip {...tip} formatter={(v) => [`${v}%`, 'Attendance']} />
                <Line type="monotone" dataKey="percentage" stroke={C.cyan} strokeWidth={2.5} dot={{ r: 3, fill: C.cyan }} />
              </LineChart></ResponsiveContainer></div>
          )}
        </Panel>

        <Panel title="Branch performance" subtitle="Attendance rate (30 days) and capacity utilisation">
          {perf.length === 0 ? <EmptyState title="No branches yet" /> : (
            <div className="h-64"><ResponsiveContainer>
              <BarChart data={perf.map((p) => ({ ...p, name: short(p.branchName) }))}>
                <CartesianGrid stroke={C.grid} strokeDasharray="3 3" vertical={false} />
                <XAxis dataKey="name" stroke={C.axis} fontSize={11} tickLine={false} />
                <YAxis stroke={C.axis} fontSize={11} domain={[0, 100]} unit="%" tickLine={false} axisLine={false} />
                <Tooltip {...tip} formatter={(v) => `${v}%`} /><Legend wrapperStyle={{ fontSize: 12 }} />
                <Bar dataKey="attendancePercentage" name="Attendance" fill={C.emerald} radius={[6, 6, 0, 0]} />
                <Bar dataKey="capacityUtilization" name="Capacity used" fill={C.violet} radius={[6, 6, 0, 0]} />
              </BarChart></ResponsiveContainer></div>
          )}
        </Panel>
      </div>

      <div className="mt-4 grid grid-cols-1 gap-4 xl:grid-cols-2">
        <Panel title="Branch scorecard" subtitle="Quick comparison of each branch">
          <div className="space-y-4">
            {perf.map((p) => (
              <div key={p.branchId}>
                <div className="mb-1 flex justify-between text-sm"><span>{p.branchName}</span><span className={`font-medium ${pctTone(p.attendancePercentage)}`}>{p.attendancePercentage}%</span></div>
                <div className="h-2 overflow-hidden rounded-full bg-navy-raised"><div className={`h-full rounded-full ${pctBar(p.attendancePercentage)}`} style={{ width: `${Math.min(100, p.attendancePercentage)}%` }} /></div>
                <p className="mt-1 text-xs text-ink-muted">{p.students} / {p.capacity} seats filled ({p.capacityUtilization}%)</p>
              </div>
            ))}
            {perf.length === 0 && <EmptyState title="No branches yet" />}
          </div>
        </Panel>

        <Panel title="Recent activities" subtitle="Latest platform events">
          {acts.length === 0 ? <EmptyState title="No activity yet" /> : (
            <ul className="space-y-3">
              {acts.map((a) => (
                <li key={a.id} className="flex gap-3">
                  <span className="mt-1.5 h-2 w-2 shrink-0 rounded-full bg-cyan" />
                  <div className="min-w-0"><p className="break-words text-sm">{a.description}</p>
                    <p className="text-xs text-ink-muted">{fmtDateTime(a.createdAt)}{a.branchName ? ` · ${a.branchName}` : ''}</p></div>
                </li>
              ))}
            </ul>
          )}
        </Panel>
      </div>
    </div>
  );
}
