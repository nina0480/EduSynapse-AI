import CrudPage from '../components/CrudPage.jsx';
import { Badge } from '../components/ui.jsx';
import { useAuth } from '../context/AuthContext.jsx';
import { canWrite } from '../utils/permissions.js';
import { fmtDate, todayISO } from '../utils/format.js';

const PHONE = /^[0-9+\-\s()]{7,20}$/;
const STATUS = [['APPLIED', 'Applied'], ['SHORTLISTED', 'Shortlisted'], ['ADMITTED', 'Admitted'], ['REJECTED', 'Rejected']].map(([value, label]) => ({ value, label }));
const BRANCHES = { endpoint: '/branches', value: 'id', label: 'name' };
const COURSES = { endpoint: '/courses', value: 'id', label: (c) => `${c.code} · ${c.name}` };

const fields = [
  { name: 'applicantName', label: 'Applicant name', required: true, maxLength: 100 },
  { name: 'email', label: 'Email', type: 'email' },
  { name: 'phone', label: 'Phone', pattern: PHONE, patternMessage: 'Enter a valid phone number' },
  { name: 'branchId', label: 'Branch', type: 'select', required: true, source: BRANCHES, asNumber: true },
  { name: 'courseId', label: 'Course applied for', type: 'select', required: true, source: COURSES, asNumber: true },
  { name: 'status', label: 'Status', type: 'select', required: true, options: STATUS, default: 'APPLIED' },
  { name: 'appliedOn', label: 'Application date', type: 'date', required: true, notFuture: true, default: todayISO() },
];

const columns = [
  { key: 'applicantName', label: 'Applicant', render: (r) => <div><div className="font-medium">{r.applicantName}</div><div className="text-xs text-ink-muted">{r.email || '—'}</div></div> },
  { key: 'branchName', label: 'Branch' },
  { key: 'courseName', label: 'Course' },
  { key: 'status', label: 'Status', render: (r) => <Badge value={r.status} /> },
  { key: 'appliedOn', label: 'Applied', render: (r) => fmtDate(r.appliedOn) },
];

export default function Admissions() {
  const { user } = useAuth();
  const filters = [
    ...(user.role === 'ADMIN' ? [{ name: 'branchId', label: 'All branches', source: BRANCHES }] : []),
    { name: 'courseId', label: 'All courses', source: COURSES },
    { name: 'status', label: 'All statuses', options: STATUS },
  ];
  return (
    <CrudPage title="Admissions" subtitle="Applications received by each branch" entity="Application" plural="Applications" endpoint="/admissions"
      columns={columns} fields={fields} filters={filters} searchPlaceholder="Search by applicant name or email…"
      canWrite={canWrite(user.role, 'admissions')} rowName={(r) => r.applicantName}
      details={(r) => [
        { label: 'Applicant', value: r.applicantName }, { label: 'Email', value: r.email }, { label: 'Phone', value: r.phone },
        { label: 'Branch', value: r.branchName }, { label: 'Course', value: r.courseName },
        { label: 'Status', value: <Badge value={r.status} /> }, { label: 'Applied on', value: fmtDate(r.appliedOn) },
      ]} />
  );
}
